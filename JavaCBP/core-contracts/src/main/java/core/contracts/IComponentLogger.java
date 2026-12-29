package core.contracts;

/**
 * REQUIRED INTERFACE (Socket): do Host cài đặt và tiêm vào Plugin lúc nạp.
 * Plugin dùng giao diện này để ghi nhật ký thao tác ngược về Host.
 */
public interface IComponentLogger {
    void log(String componentName, String message);
}
