package core.contracts;

import java.math.BigDecimal;

/**
 * Interface nghiệp vụ của cấu phần dịch vụ dùng chung "Bộ máy tính thuế".
 * Được tái sử dụng bởi: Tính thuế TNCN, Tính lương Gross → Net, Lương ngoại tệ → VNĐ.
 */
public interface ITaxEngine {

    /**
     * @param incomeBeforeTax thu nhập tháng trước thuế (VNĐ)
     * @param dependents      số người phụ thuộc
     * @param callerName      tên tính năng gọi (để ghi nhật ký minh họa việc tái sử dụng)
     */
    TaxResult calculate(BigDecimal incomeBeforeTax, int dependents, String callerName);
}
