using System.Globalization;
using Core.Contracts;

namespace Plugin.TaxCalculator;

/// <summary>
/// TÍNH NĂNG: Tính thuế TNCN hàng tháng (minh họa).
/// Không tự cài biểu thuế mà TÁI SỬ DỤNG cấu phần dịch vụ dùng chung <see cref="ITaxEngine"/>
/// (cũng được "Tính lương Gross → Net" và "Lương ngoại tệ → VNĐ" sử dụng).
/// </summary>
public class TaxCalculatorComponent : IToolComponent, IRequiresServices
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    private IComponentLogger? _logger;
    private ITaxEngine? _taxEngine;

    public string Id => "tax-calculator";
    public string Name => "Tính thuế TNCN";
    public string Version => "2.0.0";
    public string Description => "Tính thuế thu nhập cá nhân hàng tháng (minh họa) — dùng lại cấu phần TaxEngine.";

    public IReadOnlyList<Type> RequiredServices { get; } = new[] { typeof(ITaxEngine) };

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public void ResolveServices(IComponentRegistry registry) => _taxEngine = registry.Resolve<ITaxEngine>();

    public List<InputField> GetInputFields() => new()
    {
        new() { Key = "monthlyIncome", Label = "Thu nhập tháng (VNĐ)", FieldType = "number", DefaultValue = "30000000" },
        new() { Key = "dependents", Label = "Số người phụ thuộc", FieldType = "number", DefaultValue = "0" },
    };

    public string Execute(Dictionary<string, string> inputs)
    {
        if (_taxEngine is null)
        {
            _logger?.Log(Name, "Lỗi: thiếu cấu phần phụ thuộc ITaxEngine.");
            return "Lỗi: Thiếu cấu phần phụ thuộc ITaxEngine — hãy chép Plugin.TaxEngine.dll vào plugins/ rồi bấm Reload.";
        }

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

        var r = _taxEngine.Calculate(income, dependents, Name);

        var text = $"Thu nhập tính thuế: {r.TaxableIncome.ToString("#,##0", Vi)} VNĐ | " +
                   $"Số thuế phải nộp: {r.Tax.ToString("#,##0", Vi)} VNĐ";
        _logger?.Log(Name, $"Thực thi thành công (thu nhập {income.ToString("#,##0", Vi)}, {dependents} NPT): {text}");
        return text;
    }
}
