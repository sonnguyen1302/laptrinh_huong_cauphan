package core.contracts;

import java.util.List;

/**
 * DTO mô tả một ô nhập liệu động mà cấu phần yêu cầu.
 * Host dựa vào đây để tự sinh form trên giao diện.
 */
public class InputField {

    /** Khóa của tham số, VD: "value", "fromUnit". */
    private String key = "";

    /** Nhãn hiển thị, VD: "Giá trị cần đổi". */
    private String label = "";

    /** Kiểu ô nhập: "number", "text" hoặc "select". */
    private String fieldType = "text";

    private String defaultValue;

    /** Danh sách lựa chọn (dùng khi fieldType == "select"). */
    private List<String> options;

    /** Đơn vị hiển thị bên phải ô nhập (tùy chọn), VD: "VNĐ", "Người". */
    private String unit;

    /** Gợi ý nhập liệu (tùy chọn), VD: "VD: 30000000". */
    private String placeholder;

    public InputField() {
    }

    public InputField(String key, String label, String fieldType, String defaultValue, List<String> options,
                      String unit, String placeholder) {
        this.key = key;
        this.label = label;
        this.fieldType = fieldType;
        this.defaultValue = defaultValue;
        this.options = options;
        this.unit = unit;
        this.placeholder = placeholder;
    }

    public InputField(String key, String label, String fieldType, String defaultValue, List<String> options) {
        this(key, label, fieldType, defaultValue, options, null, null);
    }

    public InputField(String key, String label, String fieldType, String defaultValue) {
        this(key, label, fieldType, defaultValue, null, null, null);
    }

    public InputField(String key, String label, String fieldType, String defaultValue, String unit, String placeholder) {
        this(key, label, fieldType, defaultValue, null, unit, placeholder);
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getFieldType() { return fieldType; }
    public void setFieldType(String fieldType) { this.fieldType = fieldType; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }
}
