using App.Host.Services;
using Core.Contracts;

namespace App.Host.Models;

public class HomeViewModel
{
    public IReadOnlyList<LoadedPluginInfo> Plugins { get; set; } = Array.Empty<LoadedPluginInfo>();
    public IReadOnlyList<LoadedServiceInfo> Services { get; set; } = Array.Empty<LoadedServiceInfo>();
    public LoadedPluginInfo? SelectedInfo { get; set; }
    public IToolComponent? Selected => SelectedInfo?.Instance;
    public List<InputField> Fields { get; set; } = new();

    /// <summary>Giá trị người dùng vừa nhập (để giữ lại trên form).</summary>
    public Dictionary<string, string> Inputs { get; set; } = new();

    public string? Result { get; set; }
    public bool ResultIsError { get; set; }
    public string? Message { get; set; }
    public IReadOnlyList<LogEntry> Logs { get; set; } = Array.Empty<LogEntry>();
    public string PluginDirectory { get; set; } = string.Empty;
    public bool PluginFolderEmpty { get; set; }

    public string ValueFor(InputField field) =>
        Inputs.TryGetValue(field.Key, out var v) ? v : field.DefaultValue ?? string.Empty;
}
