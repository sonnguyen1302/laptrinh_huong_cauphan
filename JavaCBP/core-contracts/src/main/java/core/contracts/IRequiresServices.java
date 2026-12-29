package core.contracts;

import java.util.List;

/**
 * Tính năng ({@link IToolComponent}) nào cần dùng lại cấu phần dịch vụ thì cài đặt thêm interface này
 * để khai báo phụ thuộc. Host sẽ gọi {@link #resolveServices} sau {@code initialize}.
 */
public interface IRequiresServices {

    /** Danh sách interface dịch vụ cần dùng, VD: ITaxEngine.class. */
    List<Class<?>> getRequiredServices();

    /** Host tiêm sổ đăng ký để tính năng lấy cấu phần dịch vụ dùng chung. */
    void resolveServices(IComponentRegistry registry);
}
