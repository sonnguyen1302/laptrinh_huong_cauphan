namespace Core.Contracts;

/// <summary>
/// Đánh dấu một CẤU PHẦN DỊCH VỤ (service component): không có giao diện người dùng,
/// chỉ cung cấp chức năng qua một interface nghiệp vụ (VD: <see cref="ITaxEngine"/>)
/// để NHIỀU tính năng khác cùng tái sử dụng lúc runtime.
/// </summary>
public interface IServiceComponent
{
    string Name { get; }
    string Version { get; }
    string Description { get; }

    /// <summary>Host gọi khi nạp để tiêm Required Interface ghi nhật ký.</summary>
    void Initialize(IComponentLogger logger);
}
