package core.contracts;

/**
 * REQUIRED INTERFACE do Host cung cấp: sổ đăng ký các cấu phần dịch vụ dùng chung.
 * Tính năng dùng nó để lấy (resolve) cấu phần dịch vụ mà nó phụ thuộc.
 */
public interface IComponentRegistry {

    /** Trả về cấu phần cung cấp interface {@code type}, hoặc {@code null} nếu chưa được nạp. */
    <T> T resolve(Class<T> type);
}
