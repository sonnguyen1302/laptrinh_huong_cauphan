using System.Globalization;
using Core.Contracts;

namespace Plugin.ForeignSalary;

/// <summary>
/// TÍNH NĂNG MỚI: Lương ngoại tệ → VNĐ (minh họa).
/// Ghép (compose) HAI cấu phần dịch vụ dùng chung:
///   - <see cref="IExchangeRateService"/>: đổi lương ngoại tệ sang VNĐ và đổi lương Net ngược lại;
///   - <see cref="ITaxEngine"/>: tính thuế TNCN.
/// </summary>
public class ForeignSalaryComponent : IToolComponent, IRequiresServices
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");
    private const decimal InsuranceRate = 0.105m;
    private static readonly List<string> FallbackCurrencies = new() { "USD", "EUR", "JPY" };

    private IComponentLogger? _logger;
    private ITaxEngine? _taxEngine;
    private IExchangeRateService? _rates;

    public string Id => "foreign-salary";
    public string Name => "Lương ngoại tệ → VNĐ";
    public string Version => "1.0.0";
    public string Description => "Quy đổi lương ngoại tệ sang VNĐ, trừ bảo hiểm & thuế — dùng lại cả ExchangeRate và TaxEngine.";

    public IReadOnlyList<Type> RequiredServices { get; } = new[] { typeof(IExchangeRateService), typeof(ITaxEngine) };

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public void ResolveServices(IComponentRegistry registry)
    {
        _rates = registry.Resolve<IExchangeRateService>();
        _taxEngine = registry.Resolve<ITaxEngine>();
    }

    public List<InputField> GetInputFields()
    {
        var currencies = _rates?.SupportedCurrencies.Where(c => c != "VND").ToList() ?? FallbackCurrencies;
        return new List<InputField>
        {
            new() { Key = "amount", Label = "Lương Gross (ngoại tệ/tháng)", FieldType = "number", DefaultValue = "2000" },
            new() { Key = "currency", Label = "Loại tiền", FieldType = "select", DefaultValue = "USD", Options = currencies },
            new() { Key = "dependents", Label = "Số người phụ thuộc", FieldType = "number", DefaultValue = "0" },
        };
    }

    public string Execute(Dictionary<string, string> inputs)
    {
        var missing = new List<string>();
        if (_rates is null) missing.Add("IExchangeRateService (Plugin.ExchangeRate.dll)");
        if (_taxEngine is null) missing.Add("ITaxEngine (Plugin.TaxEngine.dll)");
        if (missing.Count > 0)
        {
            _logger?.Log(Name, $"Lỗi: thiếu cấu phần phụ thuộc {string.Join(", ", missing)}.");
            return $"Lỗi: Thiếu cấu phần phụ thuộc {string.Join(", ", missing)} — hãy chép vào plugins/ rồi bấm Reload.";
        }

        inputs.TryGetValue("amount", out var rawAmount);
        inputs.TryGetValue("currency", out var currency);
        inputs.TryGetValue("dependents", out var rawDependents);

        if (!decimal.TryParse(rawAmount, NumberStyles.Number, CultureInfo.InvariantCulture, out var amount) || amount < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số tiền '{rawAmount}' không hợp lệ.");
            return "Lỗi: Lương phải là một số không âm.";
        }

        if (currency is null || !_rates!.SupportedCurrencies.Contains(currency))
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: loại tiền '{currency}' không hỗ trợ.");
            return "Lỗi: Loại tiền không được hỗ trợ.";
        }

        if (string.IsNullOrWhiteSpace(rawDependents)) rawDependents = "0";
        if (!int.TryParse(rawDependents, NumberStyles.Integer, CultureInfo.InvariantCulture, out var dependents) || dependents < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số người phụ thuộc '{rawDependents}' không hợp lệ.");
            return "Lỗi: Số người phụ thuộc phải là số nguyên không âm.";
        }

        var grossVnd = Math.Round(_rates.Convert(amount, currency, "VND", Name), 0);
        var insurance = Math.Round(grossVnd * InsuranceRate, 0);
        var tax = _taxEngine!.Calculate(grossVnd - insurance, dependents, Name);
        var netVnd = grossVnd - insurance - tax.Tax;
        var netForeign = _rates.Convert(netVnd, "VND", currency, Name);

        var text = $"Gross: {amount.ToString("#,##0.##", Vi)} {currency} = {grossVnd.ToString("#,##0", Vi)} VNĐ | " +
                   $"Bảo hiểm (10,5%): {insurance.ToString("#,##0", Vi)} | Thuế TNCN: {tax.Tax.ToString("#,##0", Vi)} | " +
                   $"Net: {netVnd.ToString("#,##0", Vi)} VNĐ ≈ {netForeign.ToString("#,##0.##", Vi)} {currency} ({_rates.RateNote})";
        _logger?.Log(Name, $"Thực thi thành công: {amount.ToString("#,##0.##", Vi)} {currency} → Net {netVnd.ToString("#,##0", Vi)} VNĐ");
        return text;
    }
}
