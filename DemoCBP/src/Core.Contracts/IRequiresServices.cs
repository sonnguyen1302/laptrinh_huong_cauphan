namespace Core.Contracts;

/// <summary>
/// Tính năng (IToolComponent) nào cần dùng lại cấu phần dịch vụ thì cài đặt thêm interface này
/// để khai báo phụ thuộc. Host sẽ gọi <see cref="ResolveServices"/> sau <c>Initialize</c>.
/// </summary>
public interface IRequiresServices
{
    /// <summary>Danh sách interface dịch vụ cần dùng, VD: typeof(ITaxEngine).</summary>
    IReadOnlyList<Type> RequiredServices { get; }

    /// <summary>Host tiêm sổ đăng ký để tính năng lấy cấu phần dịch vụ dùng chung.</summary>
    void ResolveServices(IComponentRegistry registry);
}
