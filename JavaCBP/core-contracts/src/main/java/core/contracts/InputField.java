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

    public InputField() {
    }

    public InputField(String key, String label, String fieldType, String defaultValue, List<String> options) {
        this.key = key;
        this.label = label;
        this.fieldType = fieldType;
        this.defaultValue = defaultValue;
        this.options = options;
    }

    public InputField(String key, String label, String fieldType, String defaultValue) {
        this(key, label, fieldType, defaultValue, null);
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
}
