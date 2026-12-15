using System.Globalization;
using Core.Contracts;

namespace Plugin.CurrencyConverter;

/// <summary>
/// Cấu phần chuyển đổi tiền tệ dựa trên bảng tỷ giá tham chiếu CỐ ĐỊNH (chỉ mang tính minh họa).
/// </summary>
public class CurrencyConverterComponent : IToolComponent
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    // Tỷ giá minh họa: 1 đơn vị ngoại tệ = ? VND
    private static readonly Dictionary<string, decimal> ToVnd = new()
    {
        ["VND"] = 1m,
        ["USD"] = 25_000m,
        ["EUR"] = 27_000m,
        ["JPY"] = 170m,
    };

    private IComponentLogger? _logger;

    public string Id => "currency-converter";
    public string Name => "Chuyển đổi tiền tệ";
    public string Version => "1.0.0";
    public string Description => "Quy đổi VND, USD, EUR, JPY theo bảng tỷ giá tham chiếu cố định (minh họa).";

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public List<InputField> GetInputFields()
    {
        var currencies = ToVnd.Keys.ToList();
        return new List<InputField>
        {
            new() { Key = "amount", Label = "Số tiền", FieldType = "number", DefaultValue = "100" },
            new() { Key = "fromCurrency", Label = "Từ loại tiền", FieldType = "select", DefaultValue = "USD", Options = currencies },
            new() { Key = "toCurrency", Label = "Sang loại tiền", FieldType = "select", DefaultValue = "VND", Options = currencies },
        };
    }

    public string Execute(Dictionary<string, string> inputs)
    {
        inputs.TryGetValue("amount", out var rawAmount);
        inputs.TryGetValue("fromCurrency", out var from);
        inputs.TryGetValue("toCurrency", out var to);

        if (!decimal.TryParse(rawAmount, NumberStyles.Number, CultureInfo.InvariantCulture, out var amount) || amount < 0)
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: số tiền '{rawAmount}' không hợp lệ.");
            return "Lỗi: Số tiền phải là một số không âm.";
        }

        if (from is null || to is null || !ToVnd.ContainsKey(from) || !ToVnd.ContainsKey(to))
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: loại tiền không hỗ trợ ('{from}' -> '{to}').");
            return "Lỗi: Loại tiền không được hỗ trợ.";
        }

        var result = amount * ToVnd[from] / ToVnd[to];
        var rate = ToVnd[from] / ToVnd[to];

        var text = $"{amount.ToString("#,##0.##", Vi)} {from} = {result.ToString("#,##0.####", Vi)} {to} " +
                   $"(tỷ giá minh họa: 1 {from} = {rate.ToString("#,##0.######", Vi)} {to}; " +
                   "bảng tham chiếu cố định 1 USD = 25.000 VND, 1 EUR = 27.000 VND, 1 JPY = 170 VND)";
        _logger?.Log(Name, $"Thực thi thành công: {amount.ToString("#,##0.##", Vi)} {from} -> {result.ToString("#,##0.####", Vi)} {to}");
        return text;
    }
}
