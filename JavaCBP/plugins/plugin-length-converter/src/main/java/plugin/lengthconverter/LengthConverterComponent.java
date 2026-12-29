package plugin.lengthconverter;

import core.contracts.IComponentLogger;
import core.contracts.IToolComponent;
import core.contracts.InputField;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cấu phần chuyển đổi độ dài. Quy đổi về mét (m) rồi đổi sang đơn vị đích.
 */
public class LengthConverterComponent implements IToolComponent {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));

    // Hệ số quy đổi: 1 đơn vị = ? mét
    private static final Map<String, Double> TO_METER = new LinkedHashMap<>();

    static {
        TO_METER.put("m", 1.0);
        TO_METER.put("km", 1000.0);
        TO_METER.put("cm", 0.01);
        TO_METER.put("inch", 0.0254);
        TO_METER.put("ft", 0.3048);
    }

    private IComponentLogger logger;

    @Override public String getId() { return "length-converter"; }
    @Override public String getName() { return "Chuyển đổi độ dài"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getDescription() { return "Quy đổi giữa m, km, cm, inch và ft (qua đơn vị chuẩn mét)."; }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo cấu phần v" + getVersion() + ".");
    }

    @Override
    public List<InputField> getInputFields() {
        List<String> units = new ArrayList<>(TO_METER.keySet());
        return List.of(
                new InputField("value", "Giá trị cần đổi", "number", "1"),
                new InputField("fromUnit", "Từ đơn vị", "select", "m", units),
                new InputField("toUnit", "Sang đơn vị", "select", "cm", units));
    }

    @Override
    public String execute(Map<String, String> inputs) {
        String rawValue = inputs.get("value");
        String from = inputs.get("fromUnit");
        String to = inputs.get("toUnit");

        double value;
        try {
            value = Double.parseDouble(rawValue.trim());
        } catch (RuntimeException e) {
            log("Lỗi dữ liệu: giá trị '" + rawValue + "' không phải là số hợp lệ.");
            return "Lỗi: Giá trị cần đổi phải là một số hợp lệ.";
        }

        if (from == null || to == null || !TO_METER.containsKey(from) || !TO_METER.containsKey(to)) {
            log("Lỗi dữ liệu: đơn vị không hỗ trợ ('" + from + "' -> '" + to + "').");
            return "Lỗi: Đơn vị không được hỗ trợ.";
        }

        double meters = value * TO_METER.get(from);
        double result = meters / TO_METER.get(to);

        DecimalFormat df = new DecimalFormat("#,##0.######", VI);
        String text = df.format(value) + " " + from + " = " + df.format(result) + " " + to;
        log("Thực thi thành công: " + text);
        return text;
    }

    private void log(String message) {
        if (logger != null) logger.log(getName(), message);
    }
}
