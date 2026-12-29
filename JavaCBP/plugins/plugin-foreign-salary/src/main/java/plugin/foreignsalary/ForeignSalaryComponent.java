package plugin.foreignsalary;

import core.contracts.CalculationGuide;
import core.contracts.CalculationGuide.HighlightStat;
import core.contracts.IComponentLogger;
import core.contracts.IComponentRegistry;
import core.contracts.IExchangeRateService;
import core.contracts.IRequiresServices;
import core.contracts.ITaxEngine;
import core.contracts.IToolComponent;
import core.contracts.InputField;
import core.contracts.TaxResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * TÍNH NĂNG: Lương ngoại tệ → VNĐ (minh họa).
 * Ghép (compose) HAI cấu phần dịch vụ dùng chung:
 * <ul>
 *   <li>{@link IExchangeRateService}: đổi lương ngoại tệ sang VNĐ và đổi lương Net ngược lại;</li>
 *   <li>{@link ITaxEngine}: tính thuế TNCN.</li>
 * </ul>
 */
public class ForeignSalaryComponent implements IToolComponent, IRequiresServices {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));
    private static final BigDecimal INSURANCE_RATE = new BigDecimal("0.105");
    private static final List<String> FALLBACK_CURRENCIES = List.of("USD", "EUR", "JPY");

    private IComponentLogger logger;
    private ITaxEngine taxEngine;
    private IExchangeRateService rates;

    @Override public String getId() { return "foreign-salary"; }
    @Override public String getName() { return "Lương ngoại tệ → VNĐ"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getDescription() { return "Quy đổi lương Gross ngoại tệ sang VNĐ, khấu trừ bảo hiểm và thuế TNCN để tính lương Net."; }

    @Override
    public List<Class<?>> getRequiredServices() {
        return List.of(IExchangeRateService.class, ITaxEngine.class);
    }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo cấu phần v" + getVersion() + ".");
    }

    @Override
    public void resolveServices(IComponentRegistry registry) {
        rates = registry.resolve(IExchangeRateService.class);
        taxEngine = registry.resolve(ITaxEngine.class);
    }

    @Override
    public List<InputField> getInputFields() {
        List<String> currencies = rates != null
                ? rates.getSupportedCurrencies().stream().filter(c -> !c.equals("VND")).toList()
                : FALLBACK_CURRENCIES;
        return List.of(
                new InputField("amount", "Lương Gross ngoại tệ / tháng", "number", "2000", "Ngoại tệ", "VD: 2000"),
                new InputField("currency", "Loại tiền tệ", "select", "USD", currencies),
                new InputField("dependents", "Số người phụ thuộc", "number", "0", "Người", "0"));
    }

    @Override
    public CalculationGuide getCalculationGuide() {
        return new CalculationGuide(
                List.of(
                        "Quy đổi lương Gross ngoại tệ sang VNĐ theo bảng tỷ giá tham chiếu cố định (1 USD = 25.000đ, 1 EUR = 27.000đ, 1 JPY = 170đ).",
                        "Trừ khoản bảo hiểm bắt buộc 10,5% trên mức lương Gross đã quy đổi ra VNĐ.",
                        "Tính thuế TNCN lũy tiến 7 bậc sau khi giảm trừ bản thân 11.000.000đ và 4.400.000đ cho mỗi người phụ thuộc, rồi quy đổi lương Net ngược lại ngoại tệ để tiện đối chiếu."
                ),
                "Công thức: Gross (VNĐ) = Lương ngoại tệ × Tỷ giá → Bảo hiểm = 10,5% × Gross (VNĐ) → Lương Net (VNĐ) = Gross (VNĐ) − Bảo hiểm − Thuế TNCN.",
                List.of(
                        new HighlightStat("Giảm trừ bản thân", "11.000.000đ"),
                        new HighlightStat("Người phụ thuộc", "4.400.000đ / người"),
                        new HighlightStat("Bảo hiểm bắt buộc", "10,5% Gross VNĐ")
                ),
                "Bảng tỷ giá tham chiếu quy đổi lương ngoại tệ",
                List.of("Mã ngoại tệ", "Tên đồng tiền", "Tỷ giá quy đổi sang VNĐ", "Ví dụ lương Gross 2.000 đơn vị"),
                List.of(
                        List.of("USD", "Đô la Mỹ", "1 USD = 25.000 VNĐ", "50.000.000 VNĐ"),
                        List.of("EUR", "Đồng Euro", "1 EUR = 27.000 VNĐ", "54.000.000 VNĐ"),
                        List.of("JPY", "Yên Nhật", "1 JPY = 170 VNĐ", "340.000 VNĐ")
                )
        );
    }

    @Override
    public String execute(Map<String, String> inputs) {
        List<String> missing = new ArrayList<>();
        if (rates == null) missing.add("IExchangeRateService (plugin-exchange-rate.jar)");
        if (taxEngine == null) missing.add("ITaxEngine (plugin-tax-engine.jar)");
        if (!missing.isEmpty()) {
            log("Lỗi: thiếu cấu phần phụ thuộc " + String.join(", ", missing) + ".");
            return "Lỗi: Thiếu cấu phần phụ thuộc " + String.join(", ", missing) + " — hãy chép vào plugins/ rồi bấm Reload.";
        }

        String rawAmount = inputs.get("amount");
        String currency = inputs.get("currency");
        String rawDependents = inputs.get("dependents");

        BigDecimal amount = parseDecimal(rawAmount);
        if (amount == null || amount.signum() < 0) {
            log("Lỗi dữ liệu: số tiền '" + rawAmount + "' không hợp lệ.");
            return "Lỗi: Lương phải là một số không âm.";
        }

        if (currency == null || !rates.getSupportedCurrencies().contains(currency)) {
            log("Lỗi dữ liệu: loại tiền '" + currency + "' không hỗ trợ.");
            return "Lỗi: Loại tiền không được hỗ trợ.";
        }

        Integer dependents = parseDependents(rawDependents);
        if (dependents == null) {
            log("Lỗi dữ liệu: số người phụ thuộc '" + rawDependents + "' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        BigDecimal grossVnd = rates.convert(amount, currency, "VND", getName()).setScale(0, RoundingMode.HALF_UP);
        BigDecimal insurance = grossVnd.multiply(INSURANCE_RATE).setScale(0, RoundingMode.HALF_UP);
        TaxResult tax = taxEngine.calculate(grossVnd.subtract(insurance), dependents, getName());
        BigDecimal netVnd = grossVnd.subtract(insurance).subtract(tax.tax());
        BigDecimal netForeign = rates.convert(netVnd, "VND", currency, getName());

        String text = "Gross: " + fmt(amount, "#,##0.##") + " " + currency + " = " + fmt(grossVnd, "#,##0") + " VNĐ | "
                + "Bảo hiểm (10,5%): " + fmt(insurance, "#,##0") + " | Thuế TNCN: " + fmt(tax.tax(), "#,##0") + " | "
                + "Net: " + fmt(netVnd, "#,##0") + " VNĐ ≈ " + fmt(netForeign, "#,##0.##") + " " + currency
                + " (" + rates.getRateNote() + ")";
        log("Thực thi thành công: " + fmt(amount, "#,##0.##") + " " + currency + " → Net " + fmt(netVnd, "#,##0") + " VNĐ");
        return text;
    }

    private static BigDecimal parseDecimal(String raw) {
        try {
            return new BigDecimal(raw.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Integer parseDependents(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        try {
            int v = Integer.parseInt(raw.trim());
            return v >= 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String fmt(BigDecimal n, String pattern) {
        return new DecimalFormat(pattern, VI).format(n);
    }

    private void log(String message) {
        if (logger != null) logger.log(getName(), message);
    }
}
