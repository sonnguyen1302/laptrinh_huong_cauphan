namespace Core.Contracts;

/// <summary>
/// PROVIDED INTERFACE (Ball): do các Plugin cài đặt và cung cấp cho Host.
/// </summary>
public interface IToolComponent
{
    /// <summary>Mã duy nhất, VD: "length-converter".</summary>
    string Id { get; }

    /// <summary>Tên hiển thị, VD: "Chuyển đổi độ dài".</summary>
    string Name { get; }

    /// <summary>Phiên bản, VD: "1.0.0".</summary>
    string Version { get; }

    string Description { get; }

    /// <summary>Host gọi khi nạp cấu phần để tiêm Required Interface.</summary>
    void Initialize(IComponentLogger logger);

    List<InputField> GetInputFields();

    string Execute(Dictionary<string, string> inputs);
}
