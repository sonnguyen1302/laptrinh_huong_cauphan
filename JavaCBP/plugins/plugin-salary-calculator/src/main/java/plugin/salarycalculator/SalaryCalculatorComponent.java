package plugin.salarycalculator;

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
    @Override public String getDescription() { return "Trừ bảo hiểm 10,5% rồi tính thuế TNCN để ra lương thực nhận — dùng lại cấu phần TaxEngine."; }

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
                new InputField("grossSalary", "Lương Gross (VNĐ/tháng)", "number", "30000000"),
                new InputField("dependents", "Số người phụ thuộc", "number", "0"));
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
