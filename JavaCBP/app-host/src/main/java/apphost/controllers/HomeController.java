package apphost.controllers;

import apphost.services.HostLoggerService;
import apphost.services.PluginInfos.LoadedPluginInfo;
import apphost.services.PluginManager;
import core.contracts.CalculationGuide;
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
    private static final String VIEW_HOME = "home";

    /** Một dòng chi tiết trong kết quả thực thi đã tách. */
    public record ResultItem(String label, String value, boolean primary) {
        public String getLabel() { return label; }
        public String getValue() { return value; }
        public boolean isPrimary() { return primary; }
    }

    /** Dữ liệu trình bày kết quả thực thi trên giao diện chính. */
    public record ResultView(String headlineLabel, String headlineValue, List<ResultItem> items, String note) {
        public String getHeadlineLabel() { return headlineLabel; }
        public String getHeadlineValue() { return headlineValue; }
        public List<ResultItem> getItems() { return items; }
        public String getNote() { return note; }
    }

    private final PluginManager pluginManager;
    private final HostLoggerService logger;

    public HomeController(PluginManager pluginManager, HostLoggerService logger) {
        this.pluginManager = pluginManager;
        this.logger = logger;
    }

    @GetMapping({"/", ""})
    public String index(@RequestParam(required = false) String selectedId, Model model) {
        buildModel(model, selectedId, new HashMap<>());
        return VIEW_HOME;
    }

    @PostMapping("/reload")
    public String reload(@RequestParam(required = false) String selectedId, RedirectAttributes ra) {
        pluginManager.reloadPlugins();
        int count = pluginManager.getPlugins().size();
        ra.addFlashAttribute("message", count > 0
                ? "Đã nạp thành công " + count + " tính năng tính toán."
                : "Đã quét thư mục plugins/: hiện chưa có tính năng nào được nạp.");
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

        if (selected == null || !componentId.equals(selected.getInstance().getId())) {
            result = "Không tìm thấy tính năng '" + componentId + "'. Có thể file plugin đã bị gỡ — hãy bấm Nạp lại tính năng.";
            isError = true;
        } else {
            try {
                result = selected.getInstance().execute(inputs);
                isError = result != null && result.startsWith("Lỗi");
            } catch (Throwable ex) {
                logger.log("Host", "Cấu phần '" + selected.getInstance().getName() + "' ném ngoại lệ: " + ex.getMessage());
                result = "Tính năng gặp lỗi khi thực thi: " + ex.getMessage();
                isError = true;
            }
        }

        model.addAttribute("result", result);
        model.addAttribute("resultIsError", isError);
        if (result != null && !isError) {
            model.addAttribute("resultView", parseResultView(result));
        }
        return VIEW_HOME;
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
        List<LoadedPluginInfo> loadedPlugins = pluginManager.getPlugins();
        LoadedPluginInfo selected = pluginManager.findInfo(selectedId).orElse(null);

        // Tự động chọn tính năng đầu tiên nếu người dùng chưa chọn để mở vào là dùng được ngay
        if (selected == null && (selectedId == null || selectedId.isBlank()) && !loadedPlugins.isEmpty()) {
            selected = loadedPlugins.get(0);
        }

        List<InputField> fields = new ArrayList<>();
        if (selected != null) {
            try {
                List<InputField> rawFields = selected.getInstance().getInputFields();
                if (rawFields != null) {
                    fields = rawFields;
                }
            } catch (Throwable ex) {
                logger.log("Host", "Không đọc được danh sách ô nhập từ '" + selected.getInstance().getName() + "': " + ex.getMessage());
            }
        }

        // Giá trị hiển thị: ưu tiên giá trị người dùng vừa nhập, nếu không có thì dùng mặc định
        Map<String, String> values = new HashMap<>();
        for (InputField f : fields) {
            String v = inputs.get(f.getKey());
            values.put(f.getKey(), v != null ? v : (f.getDefaultValue() != null ? f.getDefaultValue() : ""));
        }

        CalculationGuide guide = safeGetCalculationGuide(selected);
        boolean hasMissingDeps = selected != null && selected.isMissingDependencies();

        model.addAttribute("plugins", loadedPlugins);
        model.addAttribute("selected", selected);
        model.addAttribute("selectedId", selected != null ? selected.getInstance().getId() : null);
        model.addAttribute("guide", guide);
        model.addAttribute("hasMissingDeps", hasMissingDeps);
        model.addAttribute("fields", fields);
        model.addAttribute("values", values);
        model.addAttribute("pluginDirectory", pluginManager.getPluginDirectory().toString());
        model.addAttribute("pluginFolderEmpty", pluginManager.isPluginFolderEmpty());
        return selected;
    }

    /** Đọc hướng dẫn tính toán an toàn, tương thích cả với file plugin .jar biên dịch từ phiên bản cũ. */
    private CalculationGuide safeGetCalculationGuide(LoadedPluginInfo selected) {
        if (selected == null) {
            return null;
        }
        try {
            return selected.getInstance().getCalculationGuide();
        } catch (Throwable ex) {
            logger.log("Host", "Bỏ qua hướng dẫn tính toán của '" + selected.getInstance().getName() + "': " + ex.getMessage());
            return null;
        }
    }

    /**
     * Tách chuỗi kết quả dạng "Nhãn 1: Giá trị 1 | Nhãn 2: Giá trị 2 (ghi chú)"
     * thành cấu trúc hiển thị trực quan gồm kết quả chính, bảng chi tiết từng bước và ghi chú.
     */
    private static ResultView parseResultView(String raw) {
        String text = raw.trim();
        String note = null;

        if (text.endsWith(")")) {
            int openIdx = text.lastIndexOf(" (");
            if (openIdx > 0) {
                note = text.substring(openIdx + 2, text.length() - 1).trim();
                text = text.substring(0, openIdx).trim();
            }
        }

        if (text.contains(" | ")) {
            String[] parts = text.split("\\s*\\|\\s*");
            List<ResultItem> items = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                int colon = part.indexOf(':');
                boolean isLast = (i == parts.length - 1);
                if (colon > 0) {
                    String label = part.substring(0, colon).trim();
                    String val = part.substring(colon + 1).trim();
                    items.add(new ResultItem(label, val, isLast));
                } else {
                    items.add(new ResultItem("Kết quả", part.trim(), isLast));
                }
            }
            ResultItem primary = items.get(items.size() - 1);
            return new ResultView(primary.label(), primary.value(), items, note);
        }

        return new ResultView("Kết quả tính toán", text, List.of(), note);
    }
}
