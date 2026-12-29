package apphost.controllers;

import apphost.services.HostLoggerService;
import apphost.services.PluginInfos.LoadedPluginInfo;
import apphost.services.PluginManager;
import core.contracts.InputField;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class HomeController {

    private static final String INPUT_PREFIX = "inputs[";

    private final PluginManager pluginManager;
    private final HostLoggerService logger;

    public HomeController(PluginManager pluginManager, HostLoggerService logger) {
        this.pluginManager = pluginManager;
        this.logger = logger;
    }

    @GetMapping("/")
    public String index(@RequestParam(required = false) String selectedId, Model model) {
        buildModel(model, selectedId, new HashMap<>());
        return "index";
    }

    @PostMapping("/reload")
    public String reload(@RequestParam(required = false) String selectedId, RedirectAttributes ra) {
        pluginManager.reloadPlugins();
        ra.addFlashAttribute("message", "Đã nạp lại cấu phần: " + pluginManager.getPlugins().size() + " tính năng, "
                + pluginManager.getServices().size() + " cấu phần dịch vụ dùng chung.");
        return redirectToIndex(selectedId, ra);
    }

    @PostMapping("/execute")
    public String execute(@RequestParam String componentId,
                          @RequestParam MultiValueMap<String, String> params,
                          Model model) {
        // Gom các tham số dạng inputs[key] thành Map<String, String>
        Map<String, String> inputs = new LinkedHashMap<>();
        params.forEach((name, values) -> {
            if (name.startsWith(INPUT_PREFIX) && name.endsWith("]") && !values.isEmpty()) {
                inputs.put(name.substring(INPUT_PREFIX.length(), name.length() - 1), values.get(0));
            }
        });

        LoadedPluginInfo selected = buildModel(model, componentId, inputs);
        String result;
        boolean isError;

        if (selected == null) {
            result = "Không tìm thấy cấu phần '" + componentId + "'. Có thể cấu phần đã bị gỡ — hãy bấm Reload.";
            isError = true;
        } else {
            try {
                result = selected.getInstance().execute(inputs);
                isError = result != null && result.startsWith("Lỗi");
            } catch (RuntimeException ex) {
                logger.log("Host", "Cấu phần '" + selected.getInstance().getName() + "' ném ngoại lệ: " + ex.getMessage());
                result = "Cấu phần gặp lỗi khi thực thi: " + ex.getMessage();
                isError = true;
            }
        }

        model.addAttribute("result", result);
        model.addAttribute("resultIsError", isError);
        // Refresh logs after execution so the plugin's callback is visible immediately
        model.addAttribute("logs", logger.getLogs());
        return "index";
    }

    @PostMapping("/clear-logs")
    public String clearLogs(@RequestParam(required = false) String selectedId, RedirectAttributes ra) {
        logger.clearLogs();
        return redirectToIndex(selectedId, ra);
    }

    private String redirectToIndex(String selectedId, RedirectAttributes ra) {
        if (selectedId != null && !selectedId.isBlank()) {
            ra.addAttribute("selectedId", selectedId);
        }
        return "redirect:/";
    }

    private LoadedPluginInfo buildModel(Model model, String selectedId, Map<String, String> inputs) {
        LoadedPluginInfo selected = pluginManager.findInfo(selectedId).orElse(null);
        List<InputField> fields = selected != null ? selected.getInstance().getInputFields() : new ArrayList<>();

        // Giá trị hiển thị: ưu tiên giá trị người dùng vừa nhập, nếu không có thì dùng mặc định
        Map<String, String> values = new HashMap<>();
        for (InputField f : fields) {
            String v = inputs.get(f.getKey());
            values.put(f.getKey(), v != null ? v : (f.getDefaultValue() != null ? f.getDefaultValue() : ""));
        }

        model.addAttribute("plugins", pluginManager.getPlugins());
        model.addAttribute("services", pluginManager.getServices());
        model.addAttribute("selected", selected);
        model.addAttribute("selectedId", selected != null ? selected.getInstance().getId() : null);
        model.addAttribute("fields", fields);
        model.addAttribute("values", values);
        model.addAttribute("logs", logger.getLogs());
        model.addAttribute("pluginDirectory", pluginManager.getPluginDirectory().toString());
        model.addAttribute("pluginFolderEmpty", pluginManager.isPluginFolderEmpty());
        return selected;
    }
}
