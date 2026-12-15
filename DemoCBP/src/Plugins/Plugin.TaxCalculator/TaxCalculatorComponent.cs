using System.Globalization;
using Core.Contracts;

namespace Plugin.TaxCalculator;

/// <summary>
/// Cấu phần tính thuế TNCN (minh họa) theo biểu thuế lũy tiến từng phần 7 bậc.
/// Giảm trừ bản thân 11.000.000 VNĐ/tháng, người phụ thuộc 4.400.000 VNĐ/người/tháng.
/// </summary>
public class TaxCalculatorComponent : IToolComponent
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    private const decimal PersonalDeduction = 11_000_000m;
    private const decimal DependentDeduction = 4_400_000m;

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

    private IComponentLogger? _logger;

    public string Id => "tax-calculator";
    public string Name => "Tính thuế TNCN";
    public string Version => "1.0.0";
    public string Description => "Tính thuế thu nhập cá nhân hàng tháng (minh họa) theo biểu lũy tiến 7 bậc.";

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public List<InputField> GetInputFields() => new()
    {
        new() { Key = "monthlyIncome", Label = "Thu nhập tháng (VNĐ)", FieldType = "number", DefaultValue = "30000000" },
        new() { Key = "dependents", Label = "Số người phụ thuộc", FieldType = "number", DefaultValue = "0" },
    };

    public string Execute(Dictionary<string, string> inputs)
    {
        inputs.TryGetValue("monthlyIncome", out var rawIncome);
        inputs.TryGetValue("dependents", out var rawDependents);

        if (!decimal.TryParse(rawIncome, NumberStyles.Number, CultureInfo.InvariantCulture, out var income) || income < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: thu nhập '{rawIncome}' không hợp lệ.");
            return "Lỗi: Thu nhập tháng phải là một số không âm.";
        }

        if (string.IsNullOrWhiteSpace(rawDependents)) rawDependents = "0";
        if (!int.TryParse(rawDependents, NumberStyles.Integer, CultureInfo.InvariantCulture, out var dependents) || dependents < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số người phụ thuộc '{rawDependents}' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        var taxable = Math.Max(0m, income - PersonalDeduction - DependentDeduction * dependents);

        decimal tax = 0m, lower = 0m;
        foreach (var (upper, rate) in Brackets)
        {
            if (taxable <= lower) break;
            var portion = Math.Min(taxable, upper) - lower;
            tax += portion * rate;
            lower = upper;
        }

        var text = $"Thu nhập tính thuế: {taxable.ToString("#,##0", Vi)} VNĐ | " +
                   $"Số thuế phải nộp: {tax.ToString("#,##0", Vi)} VNĐ";
        _logger?.Log(Name, $"Thực thi thành công (thu nhập {income.ToString("#,##0", Vi)}, {dependents} NPT): {text}");
        return text;
    }
}
