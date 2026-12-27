using System.Globalization;
using Core.Contracts;

namespace Plugin.ExchangeRate;

/// <summary>
/// CẤU PHẦN DỊCH VỤ DÙNG CHUNG: bảng tỷ giá tham chiếu CỐ ĐỊNH (minh họa).
/// Được nhiều tính năng tái sử dụng qua interface <see cref="IExchangeRateService"/>.
/// </summary>
public class ExchangeRateComponent : IServiceComponent, IExchangeRateService
{
    private static readonly CultureInfo Vi = CultureInfo.GetCultureInfo("vi-VN");

    // Tỷ giá minh họa: 1 đơn vị = ? VND
    private static readonly Dictionary<string, decimal> ToVnd = new()
    {
        ["VND"] = 1m,
        ["USD"] = 25_000m,
        ["EUR"] = 27_000m,
        ["JPY"] = 170m,
    };

    private readonly string _instanceId = Guid.NewGuid().ToString("N")[..6];
    private int _callCount;
    private IComponentLogger? _logger;

    public string Name => "Dịch vụ tỷ giá (ExchangeRate)";
    public string Version => "1.0.0";
    public string Description => "Dịch vụ dùng chung: bảng tỷ giá tham chiếu cố định VND, USD, EUR, JPY.";

    public IReadOnlyList<string> SupportedCurrencies => ToVnd.Keys.ToList();

    public string RateNote => "tỷ giá minh họa cố định: 1 USD = 25.000 VND, 1 EUR = 27.000 VND, 1 JPY = 170 VND";

    public void Initialize(IComponentLogger logger)
    {
        _logger = logger;
        _logger.Log(Name, $"Đã khởi tạo dịch vụ dùng chung (thể hiện #{_instanceId}).");
    }

    public decimal GetRate(string from, string to)
    {
        if (!ToVnd.TryGetValue(from, out var fromRate))
            throw new ArgumentException($"Không hỗ trợ loại tiền '{from}'.", nameof(from));
        if (!ToVnd.TryGetValue(to, out var toRate))
            throw new ArgumentException($"Không hỗ trợ loại tiền '{to}'.", nameof(to));
        return fromRate / toRate;
    }

    public decimal Convert(decimal amount, string from, string to, string callerName)
    {
        var result = amount * GetRate(from, to);
        var count = Interlocked.Increment(ref _callCount);
        _logger?.Log(Name, $"[#{_instanceId}] Phục vụ '{callerName}' (lần gọi thứ {count}): " +
                           $"{amount.ToString("#,##0.##", Vi)} {from} → {result.ToString("#,##0.####", Vi)} {to}.");
        return result;
    }
}
