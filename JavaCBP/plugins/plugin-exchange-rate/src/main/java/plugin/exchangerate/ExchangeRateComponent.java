package plugin.exchangerate;

import core.contracts.IComponentLogger;
import core.contracts.IExchangeRateService;
import core.contracts.IServiceComponent;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * CẤU PHẦN DỊCH VỤ DÙNG CHUNG: bảng tỷ giá tham chiếu CỐ ĐỊNH (minh họa).
 * Được nhiều tính năng tái sử dụng qua interface {@link IExchangeRateService}.
 */
public class ExchangeRateComponent implements IServiceComponent, IExchangeRateService {

    private static final DecimalFormatSymbols VI = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"));

    // Tỷ giá minh họa: 1 đơn vị = ? VND
    private static final Map<String, BigDecimal> TO_VND = new LinkedHashMap<>();

    static {
        TO_VND.put("VND", BigDecimal.ONE);
        TO_VND.put("USD", new BigDecimal("25000"));
        TO_VND.put("EUR", new BigDecimal("27000"));
        TO_VND.put("JPY", new BigDecimal("170"));
    }

    private final String instanceId = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
    private final AtomicInteger callCount = new AtomicInteger();
    private IComponentLogger logger;

    @Override public String getName() { return "Dịch vụ tỷ giá (ExchangeRate)"; }
    @Override public String getVersion() { return "1.0.0"; }
    @Override public String getDescription() { return "Dịch vụ dùng chung: bảng tỷ giá tham chiếu cố định VND, USD, EUR, JPY."; }

    @Override
    public List<String> getSupportedCurrencies() {
        return new ArrayList<>(TO_VND.keySet());
    }

    @Override
    public String getRateNote() {
        return "tỷ giá minh họa cố định: 1 USD = 25.000 VND, 1 EUR = 27.000 VND, 1 JPY = 170 VND";
    }

    @Override
    public void initialize(IComponentLogger logger) {
        this.logger = logger;
        logger.log(getName(), "Đã khởi tạo dịch vụ dùng chung (thể hiện #" + instanceId + ").");
    }

    @Override
    public BigDecimal getRate(String from, String to) {
        BigDecimal fromRate = TO_VND.get(from);
        BigDecimal toRate = TO_VND.get(to);
        if (fromRate == null) throw new IllegalArgumentException("Không hỗ trợ loại tiền '" + from + "'.");
        if (toRate == null) throw new IllegalArgumentException("Không hỗ trợ loại tiền '" + to + "'.");
        return fromRate.divide(toRate, 10, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal convert(BigDecimal amount, String from, String to, String callerName) {
        BigDecimal result = amount.multiply(getRate(from, to));
        int count = callCount.incrementAndGet();
        if (logger != null) {
            logger.log(getName(), "[#" + instanceId + "] Phục vụ '" + callerName + "' (lần gọi thứ " + count + "): "
                    + fmt(amount, "#,##0.##") + " " + from + " → " + fmt(result, "#,##0.####") + " " + to + ".");
        }
        return result;
    }

    private static String fmt(BigDecimal n, String pattern) {
        return new DecimalFormat(pattern, VI).format(n);
    }
}
