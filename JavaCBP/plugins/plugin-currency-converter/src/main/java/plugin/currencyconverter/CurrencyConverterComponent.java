package plugin.currencyconverter;

import core.contracts.CalculationGuide;
import core.contracts.CalculationGuide.HighlightStat;
import core.contracts.IComponentLogger;
import core.contracts.IComponentRegistry;
import core.contracts.IExchangeRateService;
import core.contracts.IRequiresServices;
import core.contracts.IToolComponent;
import core.contracts.InputField;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * TÍNH NĂNG: Chuyển đổi tiền tệ.
 * Không tự giữ bảng tỷ giá mà TÁI SỬ DỤNG cấu phần dịch vụ dùng chung {@link IExchangeRateService}
 * (cũng được "Lương ngoại tệ → VNĐ" sử dụng).
 */
public class CurrencyConverterComponent implements IToolComponent, IRequiresServices {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));
    private static final List<String> FALLBACK_CURRENCIES = List.of("VND", "USD", "EUR", "JPY");

    private IComponentLogger logger;
    private IExchangeRateService rates;

    @Override public String getId() { return "currency-converter"; }
    @Override public String getName() { return "Chuyển đổi tiền tệ"; }
    @Override public String getVersion() { return "2.0.0"; }
    @Override public String getDescription() { return "Quy đổi hai chiều giữa VND, USD, EUR và JPY thông qua bảng tỷ giá tham chiếu."; }

    @Override
    public List<Class<?>> getRequiredServices() {
        return List.of(IExchangeRateService.class);
    }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo cấu phần v" + getVersion() + ".");
    }

    @Override
    public void resolveServices(IComponentRegistry registry) {
        rates = registry.resolve(IExchangeRateService.class);
    }

    @Override
    public List<InputField> getInputFields() {
        List<String> currencies = rates != null ? rates.getSupportedCurrencies() : FALLBACK_CURRENCIES;
        return List.of(
                new InputField("amount", "Số tiền cần quy đổi", "number", "100", null, "VD: 100"),
                new InputField("fromCurrency", "Từ loại tiền", "select", "USD", currencies),
                new InputField("toCurrency", "Sang loại tiền", "select", "VND", currencies));
    }

    @Override
    public CalculationGuide getCalculationGuide() {
        return new CalculationGuide(
                List.of(
                        "Mọi cặp tiền tệ được quy đổi bắc cầu thông qua đồng tiền cơ sở là VNĐ với độ chính xác thập phân 10 chữ số trước khi làm tròn hiển thị.",
                        "Hỗ trợ chuyển đổi hai chiều bất kỳ giữa 4 đồng tiền: VND, USD, EUR và JPY.",
                        "Sử dụng bảng tỷ giá tham chiếu cố định từ cấu phần dịch vụ ExchangeRate để đảm bảo nhất quán trên toàn hệ thống."
                ),
                "Công thức tỷ giá chéo: Tỷ giá (A → B) = Tỷ giá (A → VNĐ) ÷ Tỷ giá (B → VNĐ). Số tiền nhận được = Số tiền gốc × Tỷ giá (A → B).",
                List.of(
                        new HighlightStat("1 USD (Đô la Mỹ)", "25.000đ"),
                        new HighlightStat("1 EUR (Euro)", "27.000đ"),
                        new HighlightStat("1 JPY (Yên Nhật)", "170đ")
                ),
                "Bảng tỷ giá cơ sở dùng trong tính toán",
                List.of("Mã tiền tệ", "Đơn vị gốc", "Giá trị quy đổi ra VNĐ", "Quy đổi ngược từ 1.000.000 VNĐ"),
                List.of(
                        List.of("USD", "1 USD", "25.000 VNĐ", "40 USD"),
                        List.of("EUR", "1 EUR", "27.000 VNĐ", "≈ 37,037 EUR"),
                        List.of("JPY", "1 JPY", "170 VNĐ", "≈ 5.882,3529 JPY"),
                        List.of("VND", "1 VND", "1 VNĐ", "1.000.000 VNĐ")
                )
        );
    }

    @Override
    public String execute(Map<String, String> inputs) {
        if (rates == null) {
            log("Lỗi: thiếu cấu phần phụ thuộc IExchangeRateService.");
            return "Lỗi: Thiếu cấu phần phụ thuộc IExchangeRateService — hãy chép plugin-exchange-rate.jar vào plugins/ rồi bấm Reload.";
        }

        String rawAmount = inputs.get("amount");
        String from = inputs.get("fromCurrency");
        String to = inputs.get("toCurrency");

        BigDecimal amount = parse(rawAmount);
        if (amount == null || amount.signum() < 0) {
            log("Lỗi dữ liệu: số tiền '" + rawAmount + "' không hợp lệ.");
            return "Lỗi: Số tiền phải là một số không âm.";
        }

        List<String> supported = rates.getSupportedCurrencies();
        if (from == null || to == null || !supported.contains(from) || !supported.contains(to)) {
            log("Lỗi dữ liệu: loại tiền không hỗ trợ ('" + from + "' -> '" + to + "').");
            return "Lỗi: Loại tiền không được hỗ trợ.";
        }

        BigDecimal result = rates.convert(amount, from, to, getName());
        BigDecimal rate = rates.getRate(from, to);

        String text = fmt(amount, "#,##0.##") + " " + from + " = " + fmt(result, "#,##0.####") + " " + to
                + " (1 " + from + " = " + fmt(rate, "#,##0.######") + " " + to + "; " + rates.getRateNote() + ")";
        log("Thực thi thành công: " + fmt(amount, "#,##0.##") + " " + from + " -> " + fmt(result, "#,##0.####") + " " + to);
        return text;
    }

    private static BigDecimal parse(String raw) {
        try {
            return new BigDecimal(raw.trim());
        } catch (RuntimeException e) {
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
