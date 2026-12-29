package core.contracts;

import java.util.List;
import java.util.Map;

/**
 * PROVIDED INTERFACE (Ball): do các Plugin cài đặt và cung cấp cho Host.
 */
public interface IToolComponent {

    /** Mã duy nhất, VD: "length-converter". */
    String getId();

    /** Tên hiển thị, VD: "Chuyển đổi độ dài". */
    String getName();

    /** Phiên bản, VD: "1.0.0". */
    String getVersion();

    String getDescription();

    /** Host gọi khi nạp cấu phần để tiêm Required Interface. */
    void initialize(IComponentLogger logger);

    List<InputField> getInputFields();

    String execute(Map<String, String> inputs);

    /**
     * Cung cấp thông tin giải thích cách tính toán, công thức và bảng tham chiếu (tùy chọn).
     * Mặc định trả về {@code null} để tương thích ngược với mọi plugin cũ.
     */
    default CalculationGuide getCalculationGuide() {
        return null;
    }
}
