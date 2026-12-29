package apphost.services;

import java.util.Map;

/**
 * ClassLoader nạp plugin TỪ BỘ NHỚ (tương đương AssemblyLoadContext collectible + LoadFromStream bên .NET).
 *
 * <ul>
 *   <li><b>Không khóa file:</b> nội dung các file .jar đã được đọc hết vào RAM ({@code Files.readAllBytes})
 *       rồi đóng file ngay, nên có thể chép đè / xóa file .jar khi server đang chạy.
 *       (Không dùng {@code URLClassLoader} vì nó giữ file .jar mở và khóa file trên Windows.)</li>
 *   <li><b>Giải phóng được:</b> mỗi lần Reload tạo một PluginClassLoader mới; khi Host bỏ hết tham chiếu tới
 *       loader cũ và các đối tượng plugin của nó, JVM sẽ thu gom (GC) và gỡ các class cũ.</li>
 *   <li><b>Định danh kiểu dùng chung:</b> các lớp thuộc gói {@code core.contracts} LUÔN được nạp từ ClassLoader cha
 *       (của Host), nhờ đó {@code IToolComponent} của Plugin chính là {@code IToolComponent} của Host.</li>
 * </ul>
 */
public class PluginClassLoader extends ClassLoader {

    private static final String CONTRACTS_PACKAGE = "core.contracts.";

    /** Tên lớp đầy đủ → bytecode (.class) đọc từ các file .jar trong bộ nhớ. */
    private final Map<String, byte[]> classBytes;

    public PluginClassLoader(String name, Map<String, byte[]> classBytes, ClassLoader parent) {
        super(name, parent);
        this.classBytes = classBytes;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            // Core.Contracts PHẢI dùng chung từ ClassLoader của Host,
            // nếu không kiểu IToolComponent của Plugin sẽ khác kiểu IToolComponent của Host.
            if (name.startsWith(CONTRACTS_PACKAGE)) {
                return getParent().loadClass(name);
            }
            // Thư viện hệ thống (java.*, ...) ưu tiên lấy từ cha; lớp của plugin sẽ rơi xuống findClass().
            return super.loadClass(name, resolve);
        }
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] bytes = classBytes.get(name);
        if (bytes == null) {
            throw new ClassNotFoundException(name);
        }
        return defineClass(name, bytes, 0, bytes.length);
    }
}
