namespace Core.Contracts;

/// <summary>Kết quả tính thuế TNCN do <see cref="ITaxEngine"/> trả về.</summary>
public class TaxResult
{
    /// <summary>Thu nhập trước thuế (đã trừ bảo hiểm nếu có).</summary>
    public decimal IncomeBeforeTax { get; init; }
    public decimal PersonalDeduction { get; init; }
    public decimal DependentDeduction { get; init; }
    public decimal TaxableIncome { get; init; }
    public decimal Tax { get; init; }
}

/// <summary>
/// Interface nghiệp vụ của cấu phần dịch vụ dùng chung "Bộ máy tính thuế".
/// Được tái sử dụng bởi: Tính thuế TNCN, Tính lương Gross → Net, Lương ngoại tệ → VNĐ.
/// </summary>
public interface ITaxEngine
{
    /// <param name="incomeBeforeTax">Thu nhập tháng trước thuế (VNĐ).</param>
    /// <param name="dependents">Số người phụ thuộc.</param>
    /// <param name="callerName">Tên tính năng gọi (để ghi nhật ký minh họa việc tái sử dụng).</param>
    TaxResult Calculate(decimal incomeBeforeTax, int dependents, string callerName);
}
