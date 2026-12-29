package core.contracts;

import java.math.BigDecimal;

/**
 * Kết quả tính thuế TNCN do {@link ITaxEngine} trả về.
 *
 * @param incomeBeforeTax    thu nhập trước thuế (đã trừ bảo hiểm nếu có)
 * @param personalDeduction  giảm trừ bản thân
 * @param dependentDeduction giảm trừ người phụ thuộc
 * @param taxableIncome      thu nhập tính thuế
 * @param tax                số thuế phải nộp
 */
public record TaxResult(
        BigDecimal incomeBeforeTax,
        BigDecimal personalDeduction,
        BigDecimal dependentDeduction,
        BigDecimal taxableIncome,
        BigDecimal tax) {
}
