using System.Reflection;
using Core.Contracts;

namespace App.Host.Services;

/// <summary>Trạng thái một phụ thuộc của tính năng.</summary>
public record DependencyStatus(string InterfaceName, bool Available, string? ProviderName);

/// <summary>Tính năng (có giao diện) đã nạp.</summary>
public class LoadedPluginInfo
{
    public required IToolComponent Instance { get; init; }
    public required string FileName { get; init; }
    public DateTime LoadedAt { get; init; }

    /// <summary>Các cấu phần dịch vụ mà tính năng này tái sử dụng.</summary>
    public List<DependencyStatus> Dependencies { get; init; } = new();
}

/// <summary>Cấu phần dịch vụ dùng chung đã nạp.</summary>
public class LoadedServiceInfo
{
    public required IServiceComponent Instance { get; init; }
    public required string FileName { get; init; }
    public DateTime LoadedAt { get; init; }

    /// <summary>Các interface nghiệp vụ mà cấu phần cung cấp (VD: ITaxEngine).</summary>
    public List<string> ProvidedInterfaces { get; init; } = new();

    /// <summary>Tên các tính năng đang tái sử dụng cấu phần này.</summary>
    public List<string> UsedBy { get; } = new();
}

/// <summary>
/// Container quản lý vòng đời cấu phần: quét thư mục plugins/, nạp từ bộ nhớ (không khóa file),
/// tiêm Required Interface, nối các tính năng với cấu phần dịch vụ dùng chung
/// và giải phóng context cũ khi nạp lại.
/// </summary>
public class PluginManager
{
    private const string HostName = "Host";

    private readonly object _sync = new();
    private readonly IComponentLogger _logger;
    private PluginLoadContext? _context;
    private List<LoadedPluginInfo> _plugins = new();
    private List<LoadedServiceInfo> _services = new();

    public string PluginDirectory { get; }

    public PluginManager(IWebHostEnvironment env, IComponentLogger logger)
    {
        _logger = logger;
        PluginDirectory = Path.Combine(env.ContentRootPath, "plugins");
        Directory.CreateDirectory(PluginDirectory);
    }

    /// <summary>Ảnh chụp (snapshot) danh sách tính năng đang nạp.</summary>
    public IReadOnlyList<LoadedPluginInfo> GetPlugins()
    {
        lock (_sync)
        {
            return _plugins.ToList();
        }
    }

    /// <summary>Ảnh chụp danh sách cấu phần dịch vụ dùng chung đang nạp.</summary>
    public IReadOnlyList<LoadedServiceInfo> GetServices()
    {
        lock (_sync)
        {
            return _services.ToList();
        }
    }

    public LoadedPluginInfo? FindInfo(string? id)
    {
        if (string.IsNullOrWhiteSpace(id)) return null;
        lock (_sync)
        {
            return _plugins.FirstOrDefault(p => p.Instance.Id == id);
        }
    }

    public IToolComponent? Find(string? id) => FindInfo(id)?.Instance;

    public void ReloadPlugins() => LoadPlugins();

    public void LoadPlugins()
    {
        lock (_sync)
        {
            // 1. Giải phóng context cũ (nếu có)
            if (_context is not null)
            {
                _plugins = new List<LoadedPluginInfo>();
                _services = new List<LoadedServiceInfo>();
                _context.Unload();
                _context = null;
                _logger.Log(HostName, "Đã giải phóng (Unload) context plugin cũ.");
            }

            // 2. Tạo context + sổ đăng ký mới
            var context = new PluginLoadContext();
            var registry = new ComponentRegistry();
            var services = new List<LoadedServiceInfo>();
            var tools = new List<LoadedPluginInfo>();

            Directory.CreateDirectory(PluginDirectory);
            var files = Directory.GetFiles(PluginDirectory, "*.dll");
            _logger.Log(HostName, $"Bắt đầu quét thư mục plugins/: tìm thấy {files.Length} file .dll.");

            // 3. Nạp assembly từ bộ nhớ để KHÔNG khóa file .dll (cho phép chép đè / xóa khi đang chạy)
            var assemblies = new List<(string FileName, Assembly Assembly)>();
            foreach (var file in files)
            {
                var fileName = Path.GetFileName(file);
                try
                {
                    var bytes = File.ReadAllBytes(file);
                    using var ms = new MemoryStream(bytes);
                    assemblies.Add((fileName, context.LoadFromStream(ms)));
                }
                catch (Exception ex)
                {
                    _logger.Log(HostName, $"Lỗi nạp file '{fileName}': {ex.GetType().Name} - {ex.Message}");
                }
            }

            // 4. PHA 1 - cấu phần dịch vụ dùng chung (phải có trước để tính năng resolve được)
            foreach (var (fileName, assembly) in assemblies)
            {
                foreach (var type in FindImplementations<IServiceComponent>(assembly))
                {
                    try
                    {
                        var service = (IServiceComponent)Activator.CreateInstance(type)!;
                        service.Initialize(_logger);

                        var provided = new List<string>();
                        foreach (var itf in GetContractInterfaces(type))
                        {
                            if (registry.Register(itf, service))
                                provided.Add(itf.Name);
                            else
                                _logger.Log(HostName, $"Bỏ qua đăng ký {itf.Name} từ '{fileName}': đã có cấu phần khác cung cấp.");
                        }

                        services.Add(new LoadedServiceInfo
                        {
                            Instance = service,
                            FileName = fileName,
                            LoadedAt = DateTime.Now,
                            ProvidedInterfaces = provided,
                        });
                        _logger.Log(HostName, $"Đã nạp cấu phần dịch vụ '{service.Name}' v{service.Version} " +
                                              $"từ '{fileName}', cung cấp: {string.Join(", ", provided)}.");
                    }
                    catch (Exception ex)
                    {
                        _logger.Log(HostName, $"Lỗi khởi tạo dịch vụ '{type.FullName}' trong '{fileName}': {ex.Message}");
                    }
                }
            }

            // 5. PHA 2 - tính năng (IToolComponent): khởi tạo, tiêm logger, nối phụ thuộc
            foreach (var (fileName, assembly) in assemblies)
            {
                foreach (var type in FindImplementations<IToolComponent>(assembly))
                {
                    try
                    {
                        var component = (IToolComponent)Activator.CreateInstance(type)!;

                        if (tools.Any(p => p.Instance.Id == component.Id))
                        {
                            _logger.Log(HostName, $"Bỏ qua '{type.FullName}' trong '{fileName}': trùng Id '{component.Id}'.");
                            continue;
                        }

                        // Tiêm Required Interface ghi nhật ký
                        component.Initialize(_logger);

                        // Tiêm Required Interface sổ đăng ký -> tính năng lấy cấu phần dịch vụ dùng chung
                        var dependencies = new List<DependencyStatus>();
                        if (component is IRequiresServices consumer)
                        {
                            consumer.ResolveServices(registry);
                            foreach (var required in consumer.RequiredServices)
                            {
                                var provider = registry.Resolve(required) as IServiceComponent;
                                dependencies.Add(new DependencyStatus(required.Name, provider is not null, provider?.Name));
                                services.FirstOrDefault(s => ReferenceEquals(s.Instance, provider))?.UsedBy.Add(component.Name);
                            }

                            var missing = dependencies.Where(d => !d.Available).Select(d => d.InterfaceName).ToList();
                            _logger.Log(HostName, missing.Count == 0
                                ? $"'{component.Name}' đã nối với dịch vụ dùng chung: {string.Join(", ", dependencies.Select(d => d.InterfaceName))}."
                                : $"CẢNH BÁO: '{component.Name}' thiếu cấu phần phụ thuộc: {string.Join(", ", missing)}.");
                        }

                        tools.Add(new LoadedPluginInfo
                        {
                            Instance = component,
                            FileName = fileName,
                            LoadedAt = DateTime.Now,
                            Dependencies = dependencies,
                        });
                        _logger.Log(HostName, $"Đã nạp tính năng '{component.Name}' v{component.Version} từ '{fileName}'.");
                    }
                    catch (Exception ex)
                    {
                        _logger.Log(HostName, $"Lỗi khởi tạo '{type.FullName}' trong '{fileName}': {ex.Message}");
                    }
                }
            }

            foreach (var (fileName, _) in assemblies.Where(a =>
                         !tools.Any(t => t.FileName == a.FileName) && !services.Any(s => s.FileName == a.FileName)))
            {
                _logger.Log(HostName, $"Bỏ qua '{fileName}': không chứa cấu phần hợp lệ (IToolComponent/IServiceComponent).");
            }

            _context = context;
            _plugins = tools;
            _services = services;
            _logger.Log(HostName, $"Hoàn tất nạp: {tools.Count} tính năng, {services.Count} cấu phần dịch vụ dùng chung.");
        }
    }

    /// <summary>Lớp public, non-abstract cài đặt <typeparamref name="T"/>.</summary>
    private static IEnumerable<Type> FindImplementations<T>(Assembly assembly) =>
        GetLoadableTypes(assembly).Where(t => t.IsPublic && t.IsClass && !t.IsAbstract
                                              && typeof(T).IsAssignableFrom(t));

    /// <summary>Interface nghiệp vụ (thuộc Core.Contracts) mà cấu phần dịch vụ cài đặt, trừ IServiceComponent.</summary>
    private static IEnumerable<Type> GetContractInterfaces(Type type) =>
        type.GetInterfaces().Where(i => i.Assembly == typeof(IServiceComponent).Assembly
                                        && i != typeof(IServiceComponent)
                                        && i != typeof(IToolComponent)
                                        && i != typeof(IRequiresServices));

    private static IEnumerable<Type> GetLoadableTypes(Assembly assembly)
    {
        try
        {
            return assembly.GetTypes();
        }
        catch (ReflectionTypeLoadException ex)
        {
            return ex.Types.Where(t => t is not null)!;
        }
    }
}
