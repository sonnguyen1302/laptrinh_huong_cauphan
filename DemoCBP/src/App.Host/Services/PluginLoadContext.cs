using System.Reflection;
using System.Runtime.Loader;

namespace App.Host.Services;

/// <summary>
/// Context nạp plugin có thể giải phóng (collectible) để hỗ trợ nạp nóng / gỡ nóng.
/// </summary>
public class PluginLoadContext : AssemblyLoadContext
{
    public PluginLoadContext() : base(name: $"PluginContext-{Guid.NewGuid():N}", isCollectible: true)
    {
    }

    protected override Assembly? Load(AssemblyName assemblyName)
    {
        // Core.Contracts PHẢI được dùng chung từ AssemblyLoadContext.Default,
        // nếu không kiểu IToolComponent của Plugin sẽ khác kiểu IToolComponent của Host.
        if (assemblyName.Name == "Core.Contracts")
        {
            return null;
        }

        // Các thư viện hệ thống (System.*, Microsoft.*) cũng ưu tiên lấy từ Default context.
        return null;
    }
}
