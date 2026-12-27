using App.Host.Models;
using App.Host.Services;
using Microsoft.AspNetCore.Mvc;

namespace App.Host.Controllers;

public class HomeController : Controller
{
    private readonly PluginManager _plugins;
    private readonly HostLoggerService _logger;

    public HomeController(PluginManager plugins, HostLoggerService logger)
    {
        _plugins = plugins;
        _logger = logger;
    }

    [HttpGet]
    public IActionResult Index(string? selectedId)
    {
        return View(BuildModel(selectedId));
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult Reload(string? selectedId)
    {
        _plugins.ReloadPlugins();
        TempData["Message"] = $"Đã nạp lại cấu phần: {_plugins.GetPlugins().Count} tính năng, " +
                              $"{_plugins.GetServices().Count} cấu phần dịch vụ dùng chung.";
        return RedirectToAction(nameof(Index), new { selectedId });
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult Execute(string componentId, Dictionary<string, string>? inputs)
    {
        inputs ??= new Dictionary<string, string>();
        var model = BuildModel(componentId);
        model.Inputs = inputs;

        if (model.Selected is null)
        {
            model.Result = $"Không tìm thấy cấu phần '{componentId}'. Có thể cấu phần đã bị gỡ — hãy bấm Reload.";
            model.ResultIsError = true;
        }
        else
        {
            try
            {
                model.Result = model.Selected.Execute(inputs);
                model.ResultIsError = model.Result.StartsWith("Lỗi", StringComparison.OrdinalIgnoreCase);
            }
            catch (Exception ex)
            {
                _logger.Log("Host", $"Cấu phần '{model.Selected.Name}' ném ngoại lệ: {ex.Message}");
                model.Result = $"Cấu phần gặp lỗi khi thực thi: {ex.Message}";
                model.ResultIsError = true;
            }
        }

        // Refresh logs after execution so the plugin's callback is visible immediately
        model.Logs = _logger.GetLogs();
        return View(nameof(Index), model);
    }

    [HttpPost]
    [ValidateAntiForgeryToken]
    public IActionResult ClearLogs(string? selectedId)
    {
        _logger.ClearLogs();
        return RedirectToAction(nameof(Index), new { selectedId });
    }

    public IActionResult Error() => Content("Đã xảy ra lỗi trong ứng dụng.");

    private HomeViewModel BuildModel(string? selectedId)
    {
        var plugins = _plugins.GetPlugins();
        var selected = _plugins.FindInfo(selectedId);

        return new HomeViewModel
        {
            Plugins = plugins,
            Services = _plugins.GetServices(),
            SelectedInfo = selected,
            Fields = selected?.Instance.GetInputFields() ?? new(),
            Message = TempData["Message"] as string,
            Logs = _logger.GetLogs(),
            PluginDirectory = _plugins.PluginDirectory,
            PluginFolderEmpty = !Directory.EnumerateFiles(_plugins.PluginDirectory, "*.dll").Any(),
        };
    }
}
