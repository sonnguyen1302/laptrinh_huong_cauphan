package apphost.services;

import core.contracts.IComponentRegistry;

import java.util.HashMap;
import java.util.Map;

/**
 * Host cài đặt Required Interface {@link IComponentRegistry}: ánh xạ interface dịch vụ → MỘT thể hiện
 * cấu phần dịch vụ. Mọi tính năng resolve cùng interface sẽ nhận CÙNG một thể hiện (tái sử dụng thật sự).
 */
public class ComponentRegistry implements IComponentRegistry {

    private final Map<Class<?>, Object> services = new HashMap<>();

    /** Đăng ký; trả về false nếu interface đã có cấu phần khác cung cấp. */
    public boolean register(Class<?> serviceInterface, Object instance) {
        return services.putIfAbsent(serviceInterface, instance) == null;
    }

    @Override
    public <T> T resolve(Class<T> type) {
        Object instance = services.get(type);
        return type.isInstance(instance) ? type.cast(instance) : null;
    }

    public Object resolveRaw(Class<?> type) {
        return services.get(type);
    }
}
