using System.Globalization;
using Core.Contracts;

namespace Plugin.TaxEngine;

/// <summary>
/// CẤU PHẦN DỊCH VỤ DÙNG CHUNG: bộ máy tính thuế TNCN theo biểu lũy tiến từng phần 7 bậc.
/// Không có giao diện; được NHIỀU tính năng tái sử dụng qua interface <see cref="ITaxEngine"/>.
/// Giảm trừ bản thân 11.000.000 VNĐ/tháng, người phụ thuộc 4.400.000 VNĐ/người/tháng (minh họa).
/// </summary>
public class TaxEngineComponent : IServiceComponent, ITaxEngine
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    private const decimal PersonalDeduction = 11_000_000m;
    private const decimal DependentDeductionPerPerson = 4_400_000m;

    // (Giới hạn trên của bậc, thuế suất). decimal.MaxValue = không giới hạn.
    private static readonly (decimal UpperBound, decimal Rate)[] Brackets =
    {
        (5_000_000m, 0.05m),
        (10_000_000m, 0.10m),
        (18_000_000m, 0.15m),
        (32_000_000m, 0.20m),
        (52_000_000m, 0.25m),
        (80_000_000m, 0.30m),
        (decimal.MaxValue, 0.35m),
    };

    // Mã thể hiện: chứng minh mọi tính năng dùng CÙNG MỘT thể hiện cấu phần
    private readonly string _instanceId = Guid.NewGuid().ToString("N")[..6];
    private int _callCount;
    private IComponentLogger? _logger;

    public string Name => "Bộ máy tính thuế (TaxEngine)";
    public string Version => "1.0.0";
    public string Description => "Dịch vụ dùng chung: biểu thuế TNCN lũy tiến 7 bậc + giảm trừ gia cảnh.";

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo dịch vụ dùng chung (thể hiện #{_instanceId}).");
    }

    public TaxResult Calculate(decimal incomeBeforeTax, int dependents, string callerName)
    {
        if (incomeBeforeTax < 0) throw new ArgumentOutOfRangeException(nameof(incomeBeforeTax));
        if (dependents < 0) throw new ArgumentOutOfRangeException(nameof(dependents));

        var dependentDeduction = DependentDeductionPerPerson * dependents;
        var taxable = Math.Max(0m, incomeBeforeTax - PersonalDeduction - dependentDeduction);

        decimal tax = 0m, lower = 0m;
        foreach (var (upper, rate) in Brackets)
        {
            if (taxable <= lower) break;
            tax += (Math.Min(taxable, upper) - lower) * rate;
            lower = upper;
        }

        var count = Interlocked.Increment(ref _callCount);
        _logger?.Log(Name, $"[#{_instanceId}] Phục vụ '{callerName}' (lần gọi thứ {count}): " +
                           $"thu nhập tính thuế {taxable.ToString("#,##0", Vi)} → thuế {tax.ToString("#,##0", Vi)} VNĐ.");

        return new TaxResult
        {
            IncomeBeforeTax = incomeBeforeTax,
            PersonalDeduction = PersonalDeduction,
            DependentDeduction = dependentDeduction,
            TaxableIncome = taxable,
            Tax = tax,
        };
    }
}
