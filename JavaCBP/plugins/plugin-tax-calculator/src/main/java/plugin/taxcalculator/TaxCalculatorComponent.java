package plugin.taxcalculator;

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
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * TÍNH NĂNG: Tính thuế TNCN hàng tháng (minh họa).
 * Không tự cài biểu thuế mà TÁI SỬ DỤNG cấu phần dịch vụ dùng chung {@link ITaxEngine}
 * (cũng được "Tính lương Gross → Net" và "Lương ngoại tệ → VNĐ" sử dụng).
 */
public class TaxCalculatorComponent implements IToolComponent, IRequiresServices {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));

    private IComponentLogger logger;
    private ITaxEngine taxEngine;

    @Override public String getId() { return "tax-calculator"; }
    @Override public String getName() { return "Tính thuế TNCN"; }
    @Override public String getVersion() { return "2.0.0"; }
    @Override public String getDescription() { return "Tính thuế thu nhập cá nhân hàng tháng theo biểu thuế lũy tiến từng phần."; }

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
                new InputField("monthlyIncome", "Thu nhập trước thuế (đã trừ bảo hiểm)", "number", "30000000", "VNĐ", "VD: 30000000"),
                new InputField("dependents", "Số người phụ thuộc", "number", "0", "Người", "0"));
    }

    @Override
    public CalculationGuide getCalculationGuide() {
        return new CalculationGuide(
                List.of(
                        "Áp dụng mức giảm trừ gia cảnh bản thân 11.000.000 VNĐ/tháng và 4.400.000 VNĐ/tháng cho mỗi người phụ thuộc.",
                        "Thu nhập nhập vào là thu nhập chịu thuế sau khi đã trừ các khoản bảo hiểm bắt buộc (nếu muốn tự động trừ bảo hiểm 10,5% từ lương Gross, hãy chọn công cụ Tính lương Gross → Net).",
                        "Thuế thu nhập cá nhân được tính theo biểu thuế lũy tiến từng phần gồm 7 bậc (từ 5% đến 35%) thông qua cấu phần TaxEngine."
                ),
                "Công thức: Thu nhập tính thuế = max(0, Thu nhập trước thuế − 11.000.000 − Số người phụ thuộc × 4.400.000). Sau đó tách phần thu nhập tính thuế vào từng bậc để nhân với thuế suất tương ứng rồi cộng dồn.",
                List.of(
                        new HighlightStat("Giảm trừ gia cảnh bản thân", "11.000.000đ"),
                        new HighlightStat("Người phụ thuộc", "4.400.000đ / người")
                ),
                "Biểu thuế TNCN lũy tiến từng phần (7 bậc)",
                List.of("Bậc", "Phần thu nhập tính thuế / tháng", "Thuế suất", "Cách tính nhanh theo bậc"),
                List.of(
                        List.of("1", "Đến 5 triệu VNĐ", "5%", "5% × TNTT"),
                        List.of("2", "Trên 5 đến 10 triệu VNĐ", "10%", "10% × TNTT − 0,25 triệu"),
                        List.of("3", "Trên 10 đến 18 triệu VNĐ", "15%", "15% × TNTT − 0,75 triệu"),
                        List.of("4", "Trên 18 đến 32 triệu VNĐ", "20%", "20% × TNTT − 1,65 triệu"),
                        List.of("5", "Trên 32 đến 52 triệu VNĐ", "25%", "25% × TNTT − 3,25 triệu"),
                        List.of("6", "Trên 52 đến 80 triệu VNĐ", "30%", "30% × TNTT − 5,85 triệu"),
                        List.of("7", "Trên 80 triệu VNĐ", "35%", "35% × TNTT − 9,85 triệu")
                )
        );
    }

    @Override
    public String execute(Map<String, String> inputs) {
        if (taxEngine == null) {
            log("Lỗi: thiếu cấu phần phụ thuộc ITaxEngine.");
            return "Lỗi: Thiếu cấu phần phụ thuộc ITaxEngine — hãy chép plugin-tax-engine.jar vào plugins/ rồi bấm Reload.";
        }

        String rawIncome = inputs.get("monthlyIncome");
        String rawDependents = inputs.get("dependents");

        BigDecimal income = parseDecimal(rawIncome);
        if (income == null || income.signum() < 0) {
            log("Lỗi dữ liệu: thu nhập '" + rawIncome + "' không hợp lệ.");
            return "Lỗi: Thu nhập tháng phải là một số không âm.";
        }

        Integer dependents = parseDependents(rawDependents);
        if (dependents == null) {
            log("Lỗi dữ liệu: số người phụ thuộc '" + rawDependents + "' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        TaxResult r = taxEngine.calculate(income, dependents, getName());

        String text = "Thu nhập tính thuế: " + fmt(r.taxableIncome()) + " VNĐ | "
                + "Số thuế phải nộp: " + fmt(r.tax()) + " VNĐ";
        log("Thực thi thành công (thu nhập " + fmt(income) + ", " + dependents + " NPT): " + text);
        return text;
    }

    private static BigDecimal parseDecimal(String raw) {
        try {
            return new BigDecimal(raw.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Trống = 0; trả về null nếu không phải số nguyên không âm. */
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
