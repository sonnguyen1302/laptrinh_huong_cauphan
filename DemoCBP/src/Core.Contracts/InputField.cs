namespace Core.Contracts;

/// <summary>
/// DTO mô tả một ô nhập liệu động mà cấu phần yêu cầu.
/// Host dựa vào đây để tự sinh form trên giao diện.
/// </summary>
public class InputField
{
    /// <summary>Khóa của tham số, VD: "value", "fromUnit".</summary>
    public string Key { get; set; } = string.Empty;

    /// <summary>Nhãn hiển thị, VD: "Giá trị cần đổi".</summary>
    public string Label { get; set; } = string.Empty;

    /// <summary>Kiểu ô nhập: "number", "text" hoặc "select".</summary>
    public string FieldType { get; set; } = "text";

    public string? DefaultValue { get; set; }

    /// <summary>Danh sách lựa chọn (dùng khi FieldType == "select").</summary>
    public List<string>? Options { get; set; }
}
