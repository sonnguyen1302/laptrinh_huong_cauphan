package plugin.salarycalculator;

import core.contracts.CalculationGuide;
import core.contracts.CalculationGuide.HighlightStat;
import core.contracts.IComponentLogger;
import core.contracts.IComponentRegistry;
import core.contracts.IRequiresServices;
import core.contracts.ITaxEngine;
import core.contracts.IToolComponent;
import core.contracts.InputField;
import core.contracts.TaxResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * TÍNH NĂNG: Tính lương Gross → Net (minh họa).
 * Tự trừ bảo hiểm bắt buộc của người lao động (BHXH 8% + BHYT 1,5% + BHTN 1% = 10,5%, chưa áp trần),
 * sau đó TÁI SỬ DỤNG cấu phần dịch vụ dùng chung {@link ITaxEngine} để tính thuế TNCN.
 */
public class SalaryCalculatorComponent implements IToolComponent, IRequiresServices {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));
    private static final BigDecimal INSURANCE_RATE = new BigDecimal("0.105");

    private IComponentLogger logger;
    private ITaxEngine taxEngine;

    @Override public String getId() { return "salary-gross-net"; }
    @Override public String getName() { return "Tính lương Gross → Net"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getDescription() { return "Khấu trừ bảo hiểm bắt buộc 10,5% và thuế TNCN để tính lương thực nhận hàng tháng."; }

    @Override
    public List<Class<?>> getRequiredServices() {
        return List.of(ITaxEngine.class);
    }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo cấu phần v" + getVersion() + ".");
    }

    @Override
    public void resolveServices(IComponentRegistry registry) {
        taxEngine = registry.resolve(ITaxEngine.class);
    }

    @Override
    public List<InputField> getInputFields() {
        return List.of(
                new InputField("grossSalary", "Thu nhập (Gross)", "number", "30000000", "VNĐ", "VD: 30000000"),
                new InputField("dependents", "Số người phụ thuộc", "number", "0", "Người", "0"));
    }

    @Override
    public CalculationGuide getCalculationGuide() {
        return new CalculationGuide(
                List.of(
                        "Trích bảo hiểm bắt buộc phần người lao động đóng 10,5% trên tổng lương Gross (gồm BHXH 8%, BHYT 1,5%, BHTN 1% — mô phỏng chưa áp mức trần đóng).",
                        "Áp dụng mức giảm trừ gia cảnh bản thân 11.000.000 VNĐ/tháng và người phụ thuộc 4.400.000 VNĐ/người/tháng.",
                        "Phần thu nhập tính thuế còn lại được đưa vào biểu thuế TNCN lũy tiến 7 bậc (5% – 35%) để tính số thuế phải nộp."
                ),
                "Công thức: Lương Net = Lương Gross − Bảo hiểm (10,5% × Gross) − Thuế TNCN. Trong đó Thu nhập tính thuế = max(0, Lương Gross − Bảo hiểm − 11.000.000 − Số NPT × 4.400.000).",
                List.of(
                        new HighlightStat("Giảm trừ gia cảnh bản thân", "11.000.000đ"),
                        new HighlightStat("Người phụ thuộc", "4.400.000đ / người"),
                        new HighlightStat("Bảo hiểm bắt buộc (NLĐ)", "10,5% Gross")
                ),
                "Các bước khấu trừ từ Lương Gross sang Lương Net",
                List.of("Bước", "Khoản mục", "Tỷ lệ / Định mức", "Diễn giải cách tính"),
                List.of(
                        List.of("1", "Bảo hiểm bắt buộc", "10,5%", "BHXH (8%) + BHYT (1,5%) + BHTN (1%) nhân với Lương Gross"),
                        List.of("2", "Thu nhập trước thuế", "89,5% Gross", "Lương Gross − Khoản bảo hiểm bắt buộc"),
                        List.of("3", "Giảm trừ gia cảnh", "11tr + 4,4tr/NPT", "Trừ giảm trừ bản thân và người phụ thuộc đăng ký"),
                        List.of("4", "Thuế TNCN lũy tiến", "5% → 35% (7 bậc)", "Tính trên phần Thu nhập tính thuế dương theo từng bậc"),
                        List.of("5", "Lương thực nhận (Net)", "Còn lại", "Lương Gross − Bảo hiểm bắt buộc − Thuế TNCN")
                )
        );
    }

    @Override
    public String execute(Map<String, String> inputs) {
        if (taxEngine == null) {
            log("Lỗi: thiếu cấu phần phụ thuộc ITaxEngine.");
            return "Lỗi: Thiếu cấu phần phụ thuộc ITaxEngine — hãy chép plugin-tax-engine.jar vào plugins/ rồi bấm Reload.";
        }

        String rawGross = inputs.get("grossSalary");
        String rawDependents = inputs.get("dependents");

        BigDecimal gross = parseDecimal(rawGross);
        if (gross == null || gross.signum() < 0) {
            log("Lỗi dữ liệu: lương Gross '" + rawGross + "' không hợp lệ.");
            return "Lỗi: Lương Gross phải là một số không âm.";
        }

        Integer dependents = parseDependents(rawDependents);
        if (dependents == null) {
            log("Lỗi dữ liệu: số người phụ thuộc '" + rawDependents + "' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        BigDecimal insurance = gross.multiply(INSURANCE_RATE).setScale(0, RoundingMode.HALF_UP);
        TaxResult tax = taxEngine.calculate(gross.subtract(insurance), dependents, getName());
        BigDecimal net = gross.subtract(insurance).subtract(tax.tax());

        String text = "Lương Gross: " + fmt(gross) + " | Bảo hiểm (10,5%): " + fmt(insurance) + " | "
                + "Thu nhập tính thuế: " + fmt(tax.taxableIncome()) + " | Thuế TNCN: " + fmt(tax.tax()) + " | "
                + "Lương Net: " + fmt(net) + " VNĐ";
        log("Thực thi thành công: Gross " + fmt(gross) + " → Net " + fmt(net) + " VNĐ");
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

    private static String fmt(BigDecimal n) {
        return new DecimalFormat("#,##0", VI).format(n);
    }

    private void log(String message) {
        if (logger != null) logger.log(getName(), message);
    }
}
