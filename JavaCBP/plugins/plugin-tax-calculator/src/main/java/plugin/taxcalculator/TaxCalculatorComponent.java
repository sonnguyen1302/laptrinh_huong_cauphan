package plugin.taxcalculator;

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
    @Override public String getDescription() { return "Tính thuế thu nhập cá nhân hàng tháng (minh họa) — dùng lại cấu phần TaxEngine."; }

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
                new InputField("monthlyIncome", "Thu nhập tháng (VNĐ)", "number", "30000000"),
                new InputField("dependents", "Số người phụ thuộc", "number", "0"));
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
