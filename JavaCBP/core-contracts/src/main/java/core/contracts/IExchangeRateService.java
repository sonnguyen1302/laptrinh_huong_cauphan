package core.contracts;

import java.math.BigDecimal;
import java.util.List;

/**
 * Interface nghiệp vụ của cấu phần dịch vụ dùng chung "Tỷ giá".
 * Được tái sử dụng bởi: Chuyển đổi tiền tệ, Lương ngoại tệ → VNĐ.
 */
public interface IExchangeRateService {

    /** Danh sách mã tiền tệ hỗ trợ, VD: VND, USD, EUR, JPY. */
    List<String> getSupportedCurrencies();

    /** Ghi chú nguồn/tính chất tỷ giá (VD: tỷ giá minh họa cố định). */
    String getRateNote();

    /** Tỷ giá: 1 {@code from} = ? {@code to}. Ném IllegalArgumentException nếu không hỗ trợ. */
    BigDecimal getRate(String from, String to);

    /** Quy đổi số tiền. {@code callerName} dùng để ghi nhật ký. */
    BigDecimal convert(BigDecimal amount, String from, String to, String callerName);
}
