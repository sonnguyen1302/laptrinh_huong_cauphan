namespace Core.Contracts;

/// <summary>
/// REQUIRED INTERFACE (Socket): do Host cài đặt và tiêm vào Plugin lúc nạp.
/// Plugin dùng giao diện này để ghi nhật ký thao tác ngược về Host.
/// </summary>
public interface IComponentLogger
{
    void Log(string componentName, string message);
}
