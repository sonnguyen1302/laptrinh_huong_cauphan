package core.contracts;

/**
 * Đánh dấu một CẤU PHẦN DỊCH VỤ (service component): không có giao diện người dùng,
 * chỉ cung cấp chức năng qua một interface nghiệp vụ (VD: {@link ITaxEngine})
 * để NHIỀU tính năng khác cùng tái sử dụng lúc runtime.
 */
public interface IServiceComponent {

    String getName();

    String getVersion();

    String getDescription();

    /** Host gọi khi nạp để tiêm Required Interface ghi nhật ký. */
    void initialize(IComponentLogger logger);
}
