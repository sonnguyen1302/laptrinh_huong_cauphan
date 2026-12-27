namespace Core.Contracts;

/// <summary>
/// REQUIRED INTERFACE do Host cung cấp: sổ đăng ký các cấu phần dịch vụ dùng chung.
/// Tính năng dùng nó để lấy (resolve) cấu phần dịch vụ mà nó phụ thuộc.
/// </summary>
public interface IComponentRegistry
{
    /// <summary>Trả về cấu phần cung cấp interface <typeparamref name="T"/>, hoặc null nếu chưa được nạp.</summary>
    T? Resolve<T>() where T : class;
}
