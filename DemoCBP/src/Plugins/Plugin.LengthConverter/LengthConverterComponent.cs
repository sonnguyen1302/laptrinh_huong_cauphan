using System.Globalization;
using Core.Contracts;

namespace Plugin.LengthConverter;

/// <summary>
/// Cấu phần chuyển đổi độ dài. Quy đổi về mét (m) rồi đổi sang đơn vị đích.
/// </summary>
public class LengthConverterComponent : IToolComponent
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    // Hệ số quy đổi: 1 đơn vị = ? mét
    private static readonly Dictionary<string, double> ToMeter = new()
    {
        ["m"] = 1.0,
        ["km"] = 1000.0,
        ["cm"] = 0.01,
        ["inch"] = 0.0254,
        ["ft"] = 0.3048,
    };

    private IComponentLogger? _logger;

    public string Id => "length-converter";
    public string Name => "Chuyển đổi độ dài";
    public string Version => "1.0.0";
    public string Description => "Quy đổi giữa m, km, cm, inch và ft (qua đơn vị chuẩn mét).";

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo cấu phần v{Version}.");
    }

    public List<InputField> GetInputFields()
    {
        var units = ToMeter.Keys.ToList();
        return new List<InputField>
        {
            new() { Key = "value", Label = "Giá trị cần đổi", FieldType = "number", DefaultValue = "1" },
            new() { Key = "fromUnit", Label = "Từ đơn vị", FieldType = "select", DefaultValue = "m", Options = units },
            new() { Key = "toUnit", Label = "Sang đơn vị", FieldType = "select", DefaultValue = "cm", Options = units },
        };
    }

    public string Execute(Dictionary<string, string> inputs)
    {
        inputs.TryGetValue("value", out var rawValue);
        inputs.TryGetValue("fromUnit", out var from);
        inputs.TryGetValue("toUnit", out var to);

        if (!double.TryParse(rawValue, NumberStyles.Float, CultureInfo.InvariantCulture, out var value))
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: giá trị '{rawValue}' không phải là số hợp lệ.");
            return "Lỗi: Giá trị cần đổi phải là một số hợp lệ.";
        }

        if (from is null || to is null || !ToMeter.ContainsKey(from) || !ToMeter.ContainsKey(to))
        {
            _logger?.Log(Name, $"Lỗi dữ liệu: đơn vị không hỗ trợ ('{from}' -> '{to}').");
            return "Lỗi: Đơn vị không được hỗ trợ.";
        }

        var meters = value * ToMeter[from];
        var result = meters / ToMeter[to];

        var text = $"{value.ToString("#,##0.######", Vi)} {from} = {result.ToString("#,##0.######", Vi)} {to}";
        _logger?.Log(Name, $"Thực thi thành công: {text}");
        return text;
    }
}
