package plugin.taxengine;

import core.contracts.IComponentLogger;
import core.contracts.IServiceComponent;
import core.contracts.ITaxEngine;
import core.contracts.TaxResult;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * CẤU PHẦN DỊCH VỤ DÙNG CHUNG: bộ máy tính thuế TNCN theo biểu lũy tiến từng phần 7 bậc.
 * Không có giao diện; được NHIỀU tính năng tái sử dụng qua interface {@link ITaxEngine}.
 * Giảm trừ bản thân 11.000.000 VNĐ/tháng, người phụ thuộc 4.400.000 VNĐ/người/tháng (minh họa).
 */
public class TaxEngineComponent implements IServiceComponent, ITaxEngine {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));

    private static final BigDecimal PERSONAL_DEDUCTION = new BigDecimal("11000000");
    private static final BigDecimal DEPENDENT_DEDUCTION_PER_PERSON = new BigDecimal("4400000");

    /** Giới hạn trên của từng bậc (null = không giới hạn) và thuế suất tương ứng. */
    private static final BigDecimal[] UPPER_BOUNDS = {
            new BigDecimal("5000000"), new BigDecimal("10000000"), new BigDecimal("18000000"),
            new BigDecimal("32000000"), new BigDecimal("52000000"), new BigDecimal("80000000"), null
    };
    private static final BigDecimal[] RATES = {
            new BigDecimal("0.05"), new BigDecimal("0.10"), new BigDecimal("0.15"),
            new BigDecimal("0.20"), new BigDecimal("0.25"), new BigDecimal("0.30"), new BigDecimal("0.35")
    };

    // Mã thể hiện: chứng minh mọi tính năng dùng CÙNG MỘT thể hiện cấu phần
    private final String instanceId = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    private final AtomicInteger callCount = new AtomicInteger();
    private IComponentLogger logger;

    @Override public String getName() { return "Bộ máy tính thuế (TaxEngine)"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getDescription() { return "Dịch vụ dùng chung: biểu thuế TNCN lũy tiến 7 bậc + giảm trừ gia cảnh."; }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo dịch vụ dùng chung (thể hiện #" + instanceId + ").");
    }

    @Override
    public TaxResult calculate(BigDecimal incomeBeforeTax, int dependents, String callerName) {
        if (incomeBeforeTax == null || incomeBeforeTax.signum() < 0) throw new IllegalArgumentException("incomeBeforeTax");
        if (dependents < 0) throw new IllegalArgumentException("dependents");

        BigDecimal dependentDeduction = DEPENDENT_DEDUCTION_PER_PERSON.multiply(BigDecimal.valueOf(dependents));
        BigDecimal taxable = incomeBeforeTax.subtract(PERSONAL_DEDUCTION).subtract(dependentDeduction).max(BigDecimal.ZERO);

        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal lower = BigDecimal.ZERO;
        for (int i = 0; i < RATES.length; i++) {
            if (taxable.compareTo(lower) <= 0) break;
            BigDecimal upper = UPPER_BOUNDS[i];
            BigDecimal top = upper == null ? taxable : taxable.min(upper);
            tax = tax.add(top.subtract(lower).multiply(RATES[i]));
            if (upper == null) break;
            lower = upper;
        }

        int count = callCount.incrementAndGet();
        if (logger != null) {
            logger.log(getName(), "[#" + instanceId + "] Phục vụ '" + callerName + "' (lần gọi thứ " + count + "): "
                    + "thu nhập tính thuế " + fmt(taxable) + " → thuế " + fmt(tax) + " VNĐ.");
        }
        return new TaxResult(incomeBeforeTax, PERSONAL_DEDUCTION, dependentDeduction, taxable, tax);
    }

    private static String fmt(BigDecimal n) {
        return new DecimalFormat("#,##0", VI).format(n);
    }
}
