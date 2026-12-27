namespace Core.Contracts;

/// <summary>
/// Interface nghiệp vụ của cấu phần dịch vụ dùng chung "Tỷ giá".
/// Được tái sử dụng bởi: Chuyển đổi tiền tệ, Lương ngoại tệ → VNĐ.
/// </summary>
public interface IExchangeRateService
{
    /// <summary>Danh sách mã tiền tệ hỗ trợ, VD: VND, USD, EUR, JPY.</summary>
    IReadOnlyList<string> SupportedCurrencies { get; }

    /// <summary>Ghi chú nguồn/tính chất tỷ giá (VD: tỷ giá minh họa cố định).</summary>
    string RateNote { get; }

    /// <summary>Tỷ giá: 1 <paramref name="from"/> = ? <paramref name="to"/>. Ném ArgumentException nếu không hỗ trợ.</summary>
    decimal GetRate(string from, string to);

    /// <summary>Quy đổi số tiền. <paramref name="callerName"/> dùng để ghi nhật ký.</summary>
    decimal Convert(decimal amount, string from, string to, string callerName);
}
