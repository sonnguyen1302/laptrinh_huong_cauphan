using System.Globalization;
using Core.Contracts;

namespace Plugin.CurrencyConverter;

/// <summary>
/// TÍNH NĂNG: Chuyển đổi tiền tệ.
/// Không tự giữ bảng tỷ giá mà TÁI SỬ DỤNG cấu phần dịch vụ dùng chung <see cref="IExchangeRateService"/>
/// (cũng được "Lương ngoại tệ → VNĐ" sử dụng).
/// </summary>
public class CurrencyConverterComponent : IToolComponent, IRequiresServices
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");
    private static readonly List<string> FallbackCurrencies = new() { "VND", "USD", "EUR", "JPY" };

    private IComponentLogger? _logger;
    private IExchangeRateService? _rates;

    public string Id => "currency-converter";
    public string Name => "Chuyển đổi tiền tệ";
    public string Version => "2.0.0";
    public string Description => "Quy đổi VND, USD, EUR, JPY — dùng lại cấu phần ExchangeRate.";

    public IReadOnlyList<Type> RequiredServices { get; } = new[] { typeof(IExchangeRateService) };

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public void ResolveServices(IComponentRegistry registry) => _rates = registry.Resolve<IExchangeRateService>();

    public List<InputField> GetInputFields()
    {
        var currencies = _rates?.SupportedCurrencies.ToList() ?? FallbackCurrencies;
        return new List<InputField>
        {
            new() { Key = "amount", Label = "Số tiền", FieldType = "number", DefaultValue = "100" },
            new() { Key = "fromCurrency", Label = "Từ loại tiền", FieldType = "select", DefaultValue = "USD", Options = currencies },
            new() { Key = "toCurrency", Label = "Sang loại tiền", FieldType = "select", DefaultValue = "VND", Options = currencies },
        };
    }

    public string Execute(Dictionary<string, string> inputs)
    {
        if (_rates is null)
        {
            _logger?.Log(Name, "Lỗi: thiếu cấu phần phụ thuộc IExchangeRateService.");
            return "Lỗi: Thiếu cấu phần phụ thuộc IExchangeRateService — hãy chép Plugin.ExchangeRate.dll vào plugins/ rồi bấm Reload.";
        }

        inputs.TryGetValue("amount", out var rawAmount);
        inputs.TryGetValue("fromCurrency", out var from);
        inputs.TryGetValue("toCurrency", out var to);

        if (!decimal.TryParse(rawAmount, NumberStyles.Number, CultureInfo.InvariantCulture, out var amount) || amount < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số tiền '{rawAmount}' không hợp lệ.");
            return "Lỗi: Số tiền phải là một số không âm.";
        }

        if (from is null || to is null || !_rates.SupportedCurrencies.Contains(from) || !_rates.SupportedCurrencies.Contains(to))
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: loại tiền không hỗ trợ ('{from}' -> '{to}').");
            return "Lỗi: Loại tiền không được hỗ trợ.";
        }

        var result = _rates.Convert(amount, from, to, Name);
        var rate = _rates.GetRate(from, to);

        var text = $"{amount.ToString("#,##0.##", Vi)} {from} = {result.ToString("#,##0.####", Vi)} {to} " +
                   $"(1 {from} = {rate.ToString("#,##0.######", Vi)} {to}; {_rates.RateNote})";
        _logger?.Log(Name, $"Thực thi thành công: {amount.ToString("#,##0.##", Vi)} {from} -> {result.ToString("#,##0.####", Vi)} {to}");
        return text;
    }
}
