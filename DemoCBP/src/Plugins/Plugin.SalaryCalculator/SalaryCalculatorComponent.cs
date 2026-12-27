using System.Globalization;
using Core.Contracts;

namespace Plugin.SalaryCalculator;

/// <summary>
/// TÍNH NĂNG MỚI: Tính lương Gross → Net (minh họa).
/// Tự trừ bảo hiểm bắt buộc của người lao động (BHXH 8% + BHYT 1,5% + BHTN 1% = 10,5%, chưa áp trần),
/// sau đó TÁI SỬ DỤNG cấu phần dịch vụ dùng chung <see cref="ITaxEngine"/> để tính thuế TNCN.
/// </summary>
public class SalaryCalculatorComponent : IToolComponent, IRequiresServices
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");
    private const decimal InsuranceRate = 0.105m;

    private IComponentLogger? _logger;
    private ITaxEngine? _taxEngine;

    public string Id => "salary-gross-net";
    public string Name => "Tính lương Gross → Net";
    public string Version => "1.0.0";
    public string Description => "Trừ bảo hiểm 10,5% rồi tính thuế TNCN để ra lương thực nhận — dùng lại cấu phần TaxEngine.";

    public IReadOnlyList<Type> RequiredServices { get; } = new[] { typeof(ITaxEngine) };

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public void ResolveServices(IComponentRegistry registry) => _taxEngine = registry.Resolve<ITaxEngine>();

    public List<InputField> GetInputFields() => new()
    {
        new() { Key = "grossSalary", Label = "Lương Gross (VNĐ/tháng)", FieldType = "number", DefaultValue = "30000000" },
        new() { Key = "dependents", Label = "Số người phụ thuộc", FieldType = "number", DefaultValue = "0" },
    };

    public string Execute(Dictionary<string, string> inputs)
    {
        if (_taxEngine is null)
        {
            _logger?.Log(Name, "Lỗi: thiếu cấu phần phụ thuộc ITaxEngine.");
            return "Lỗi: Thiếu cấu phần phụ thuộc ITaxEngine — hãy chép Plugin.TaxEngine.dll vào plugins/ rồi bấm Reload.";
        }

        inputs.TryGetValue("grossSalary", out var rawGross);
        inputs.TryGetValue("dependents", out var rawDependents);

        if (!decimal.TryParse(rawGross, NumberStyles.Number, CultureInfo.InvariantCulture, out var gross) || gross < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: lương Gross '{rawGross}' không hợp lệ.");
            return "Lỗi: Lương Gross phải là một số không âm.";
        }

        if (string.IsNullOrWhiteSpace(rawDependents)) rawDependents = "0";
        if (!int.TryParse(rawDependents, NumberStyles.Integer, CultureInfo.InvariantCulture, out var dependents) || dependents < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số người phụ thuộc '{rawDependents}' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        var insurance = Math.Round(gross * InsuranceRate, 0);
        var tax = _taxEngine.Calculate(gross - insurance, dependents, Name);
        var net = gross - insurance - tax.Tax;

        var text = $"Lương Gross: {gross.ToString("#,##0", Vi)} | Bảo hiểm (10,5%): {insurance.ToString("#,##0", Vi)} | " +
                   $"Thu nhập tính thuế: {tax.TaxableIncome.ToString("#,##0", Vi)} | Thuế TNCN: {tax.Tax.ToString("#,##0", Vi)} | " +
                   $"Lương Net: {net.ToString("#,##0", Vi)} VNĐ";
        _logger?.Log(Name, $"Thực thi thành công: Gross {gross.ToString("#,##0", Vi)} → Net {net.ToString("#,##0", Vi)} VNĐ");
        return text;
    }
}
