using Core.Contracts;

namespace App.Host.Services;

/// <summary>
/// Host cài đặt Required Interface <see cref="IComponentRegistry"/>: ánh xạ interface dịch vụ → MỘT thể hiện
/// cấu phần dịch vụ. Mọi tính năng resolve cùng interface sẽ nhận CÙNG một thể hiện (tái sử dụng thật sự).
/// </summary>
public class ComponentRegistry : IComponentRegistry
{
    private readonly Dictionary<Type, object> _services = new();

    /// <summary>Đăng ký; trả về false nếu interface đã có cấu phần khác cung cấp.</summary>
    public bool Register(Type serviceInterface, object instance) =>
        _services.TryAdd(serviceInterface, instance);

    public T? Resolve<T>() where T : class =>
        _services.TryGetValue(typeof(T), out var instance) ? instance as T : null;

    public object? Resolve(Type serviceInterface) =>
        _services.TryGetValue(serviceInterface, out var instance) ? instance : null;
}
