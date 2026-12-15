using System.Reflection;
using Core.Contracts;

namespace App.Host.Services;

public class LoadedPluginInfo
{
    public required IToolComponent Instance { get; init; }
    public required string FileName { get; init; }
    public DateTime LoadedAt { get; init; }
}

/// <summary>
/// Container quản lý vòng đời cấu phần: quét thư mục plugins/, nạp từ bộ nhớ (không khóa file),
/// tiêm Required Interface và giải phóng context cũ khi nạp lại.
/// </summary>
public class PluginManager
{
    private const string HostName = "Host";

    private readonly object _sync = new();
    private readonly IComponentLogger _logger;
    private PluginLoadContext? _context;
    private List<LoadedPluginInfo> _plugins = new();

    public string PluginDirectory { get; }

    public PluginManager(IWebHostEnvironment env, IComponentLogger logger)
    {
        _logger = logger;
        PluginDirectory = Path.Combine(env.ContentRootPath, "plugins");
        Directory.CreateDirectory(PluginDirectory);
    }

    /// <summary>Ảnh chụp (snapshot) danh sách plugin đang nạp.</summary>
    public IReadOnlyList<LoadedPluginInfo> GetPlugins()
    {
        lock (_sync)
        {
            return _plugins.ToList();
        }
    }

    public IToolComponent? Find(string? id)
    {
        if (string.IsNullOrWhiteSpace(id)) return null;
        lock (_sync)
        {
            return _plugins.FirstOrDefault(p => p.Instance.Id == id)?.Instance;
        }
    }

    public void ReloadPlugins() => LoadPlugins();

    public void LoadPlugins()
    {
        lock (_sync)
        {
            // 1. Giải phóng context cũ (nếu có)
            if (_context is not null)
            {
                _plugins = new List<LoadedPluginInfo>();
                _context.Unload();
                _context = null;
                _logger.Log(HostName, "Đã giải phóng (Unload) context plugin cũ.");
            }

            // 2. Tạo context mới
            var context = new PluginLoadContext();
            var loaded = new List<LoadedPluginInfo>();

            Directory.CreateDirectory(PluginDirectory);
            var files = Directory.GetFiles(PluginDirectory, "*.dll");
            _logger.Log(HostName, $"Bắt đầu quét thư mục plugins/: tìm thấy {files.Length} file .dll.");

            foreach (var file in files)
            {
                var fileName = Path.GetFileName(file);
                try
                {
                    // 3. Nạp từ bộ nhớ để KHÔNG khóa file .dll (cho phép chép đè / xóa khi đang chạy)
                    var bytes = File.ReadAllBytes(file);
                    using var ms = new MemoryStream(bytes);
                    var assembly = context.LoadFromStream(ms);

                    // 4. Reflection: tìm lớp public, non-abstract cài đặt IToolComponent
                    var types = GetLoadableTypes(assembly)
                        .Where(t => t.IsPublic && t.IsClass && !t.IsAbstract
                                    && typeof(IToolComponent).IsAssignableFrom(t))
                        .ToList();

                    if (types.Count == 0)
                    {
                        _logger.Log(HostName, $"Bỏ qua '{fileName}': không tìm thấy lớp nào cài đặt IToolComponent.");
                        continue;
                    }

                    foreach (var type in types)
                    {
                        try
                        {
                            var component = (IToolComponent)Activator.CreateInstance(type)!;

                            if (loaded.Any(p => p.Instance.Id == component.Id))
                            {
                                _logger.Log(HostName, $"Bỏ qua '{type.FullName}' trong '{fileName}': trùng Id '{component.Id}'.");
                                continue;
                            }

                            // 5. Tiêm Required Interface
                            component.Initialize(_logger);

                            loaded.Add(new LoadedPluginInfo
                            {
                                Instance = component,
                                FileName = fileName,
                                LoadedAt = DateTime.Now,
                            });
                            _logger.Log(HostName, $"Đã nạp cấu phần '{component.Name}' v{component.Version} từ '{fileName}'.");
                        }
                        catch (Exception ex)
                        {
                            _logger.Log(HostName, $"Lỗi khởi tạo '{type.FullName}' trong '{fileName}': {ex.Message}");
                        }
                    }
                }
                catch (Exception ex)
                {
                    _logger.Log(HostName, $"Lỗi nạp file '{fileName}': {ex.GetType().Name} - {ex.Message}");
                }
            }

            _context = context;
            _plugins = loaded;
            _logger.Log(HostName, $"Hoàn tất nạp: {loaded.Count} cấu phần đang hoạt động.");
        }
    }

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
