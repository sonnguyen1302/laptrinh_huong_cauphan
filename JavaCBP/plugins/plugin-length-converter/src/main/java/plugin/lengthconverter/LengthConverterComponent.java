package plugin.lengthconverter;

import core.contracts.CalculationGuide;
import core.contracts.CalculationGuide.HighlightStat;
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
    @Override public String getDescription() { return "Quy đổi chính xác giữa hệ mét (m, km, cm) và hệ Anh – Mỹ (inch, ft)."; }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo cấu phần v" + getVersion() + ".");
    }

    @Override
    public List<InputField> getInputFields() {
        List<String> units = new ArrayList<>(TO_METER.keySet());
        return List.of(
                new InputField("value", "Giá trị độ dài cần đổi", "number", "1", null, "VD: 1"),
                new InputField("fromUnit", "Từ đơn vị", "select", "m", units),
                new InputField("toUnit", "Sang đơn vị", "select", "cm", units));
    }

    @Override
    public CalculationGuide getCalculationGuide() {
        return new CalculationGuide(
                List.of(
                        "Sử dụng đơn vị chuẩn quốc tế SI là mét (m) làm trung gian để tránh phải lưu bảng quy đổi chéo N × N.",
                        "Hệ số hệ Anh – Mỹ theo chuẩn quốc tế chính xác: 1 inch = 2,54 cm (0,0254 m) và 1 foot (ft) = 12 inch = 0,3048 m.",
                        "Kết quả hiển thị tối đa 6 chữ số thập phân và tự động lược bỏ số 0 thừa ở cuối."
                ),
                "Công thức 2 bước: Giá trị chuẩn (m) = Giá trị nhập × Hệ số đơn vị nguồn → Kết quả = Giá trị chuẩn (m) ÷ Hệ số đơn vị đích.",
                List.of(
                        new HighlightStat("Hệ mét (SI)", "1 km = 1.000 m · 1 m = 100 cm"),
                        new HighlightStat("Hệ Anh – Mỹ", "1 ft = 0,3048 m · 1 inch = 0,0254 m")
                ),
                "Bảng hệ số quy đổi chuẩn về đơn vị mét (m)",
                List.of("Ký hiệu", "Tên đơn vị", "Hệ số quy đổi ra mét (m)", "Tương đương khi đổi từ 1 m"),
                List.of(
                        List.of("km", "Kilômét", "1 km = 1.000 m", "0,001 km"),
                        List.of("m", "Mét (đơn vị chuẩn)", "1 m = 1 m", "1 m"),
                        List.of("cm", "Xentimét", "1 cm = 0,01 m", "100 cm"),
                        List.of("ft", "Foot (Feet)", "1 ft = 0,3048 m", "≈ 3,28084 ft"),
                        List.of("inch", "Inch", "1 inch = 0,0254 m", "≈ 39,370079 inch")
                )
        );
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
