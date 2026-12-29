package apphost.services;

import apphost.services.PluginInfos.DependencyStatus;
import apphost.services.PluginInfos.LoadedPluginInfo;
import apphost.services.PluginInfos.LoadedServiceInfo;
import core.contracts.IComponentLogger;
import core.contracts.IRequiresServices;
import core.contracts.IServiceComponent;
import core.contracts.IToolComponent;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

/**
 * Container quản lý vòng đời cấu phần: quét thư mục plugins/, nạp từ bộ nhớ (không khóa file),
 * tiêm Required Interface, nối các tính năng với cấu phần dịch vụ dùng chung
 * và giải phóng ClassLoader cũ khi nạp lại.
 */
@Component
public class PluginManager {

    private static final String HOST_NAME = "Host";

    private final Object sync = new Object();
    private final IComponentLogger logger;
    private final Path pluginDirectory;

    private PluginClassLoader classLoader;
    private List<LoadedPluginInfo> plugins = new ArrayList<>();
    private List<LoadedServiceInfo> services = new ArrayList<>();

    public PluginManager(IComponentLogger logger, @Value("${cbp.plugins-dir:plugins}") String pluginsDir) {
        this.logger = logger;
        this.pluginDirectory = Paths.get(pluginsDir).toAbsolutePath().normalize();
    }

    /** Nạp cấu phần ngay khi ứng dụng khởi động. */
    @PostConstruct
    public void init() {
        loadPlugins();
    }

    public Path getPluginDirectory() {
        return pluginDirectory;
    }

    /** Ảnh chụp (snapshot) danh sách tính năng đang nạp. */
    public List<LoadedPluginInfo> getPlugins() {
        synchronized (sync) {
            return new ArrayList<>(plugins);
        }
    }

    /** Ảnh chụp danh sách cấu phần dịch vụ dùng chung đang nạp. */
    public List<LoadedServiceInfo> getServices() {
        synchronized (sync) {
            return new ArrayList<>(services);
        }
    }

    public Optional<LoadedPluginInfo> findInfo(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        synchronized (sync) {
            return plugins.stream().filter(p -> id.equals(p.getInstance().getId())).findFirst();
        }
    }

    public boolean isPluginFolderEmpty() {
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(pluginDirectory, "*.jar")) {
            return !ds.iterator().hasNext();
        } catch (IOException e) {
            return true;
        }
    }

    public void reloadPlugins() {
        loadPlugins();
    }

    public void loadPlugins() {
        synchronized (sync) {
            // 1. Giải phóng ClassLoader cũ: bỏ mọi tham chiếu tới đối tượng plugin + loader để GC gỡ class cũ
            if (classLoader != null) {
                plugins = new ArrayList<>();
                services = new ArrayList<>();
                classLoader = null;
                logger.log(HOST_NAME, "Đã giải phóng ClassLoader plugin cũ (chờ GC thu gom).");
            }

            try {
                Files.createDirectories(pluginDirectory);
            } catch (IOException e) {
                logger.log(HOST_NAME, "Không tạo được thư mục plugins/: " + e.getMessage());
                return;
            }

            List<Path> files = listJarFiles();
            logger.log(HOST_NAME, "Bắt đầu quét thư mục plugins/: tìm thấy " + files.size() + " file .jar.");

            // 2. Đọc từng .jar vào BỘ NHỚ (Files.readAllBytes đóng file ngay => không khóa file)
            Map<String, byte[]> allClassBytes = new HashMap<>();
            Map<String, List<String>> classesByFile = new LinkedHashMap<>();
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                try {
                    Map<String, byte[]> entries = readJarIntoMemory(Files.readAllBytes(file));
                    if (entries.isEmpty()) {
                        logger.log(HOST_NAME, "Bỏ qua '" + fileName + "': không phải file .jar hợp lệ hoặc không chứa class.");
                        continue;
                    }
                    List<String> names = new ArrayList<>();
                    for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                        if (allClassBytes.putIfAbsent(e.getKey(), e.getValue()) == null) {
                            names.add(e.getKey());
                        } else {
                            logger.log(HOST_NAME, "Bỏ qua lớp trùng tên '" + e.getKey() + "' trong '" + fileName + "'.");
                        }
                    }
                    classesByFile.put(fileName, names);
                } catch (Exception ex) {
                    logger.log(HOST_NAME, "Lỗi nạp file '" + fileName + "': " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
                }
            }

            // 3. Tạo ClassLoader mới; cha = ClassLoader đã nạp Core.Contracts của Host
            PluginClassLoader loader = new PluginClassLoader(
                    "PluginContext-" + UUID.randomUUID().toString().substring(0, 8),
                    allClassBytes,
                    IToolComponent.class.getClassLoader());

            ComponentRegistry registry = new ComponentRegistry();
            List<LoadedServiceInfo> newServices = new ArrayList<>();
            List<LoadedPluginInfo> newTools = new ArrayList<>();

            // 4. PHA 1 - cấu phần dịch vụ dùng chung (phải có trước để tính năng resolve được)
            for (Map.Entry<String, List<String>> entry : classesByFile.entrySet()) {
                String fileName = entry.getKey();
                for (Class<?> type : findImplementations(loader, entry.getValue(), IServiceComponent.class, fileName)) {
                    try {
                        IServiceComponent service = (IServiceComponent) newInstance(type);
                        service.initialize(logger);

                        List<String> provided = new ArrayList<>();
                        for (Class<?> itf : getContractInterfaces(type)) {
                            if (registry.register(itf, service)) {
                                provided.add(itf.getSimpleName());
                            } else {
                                logger.log(HOST_NAME, "Bỏ qua đăng ký " + itf.getSimpleName() + " từ '" + fileName + "': đã có cấu phần khác cung cấp.");
                            }
                        }

                        newServices.add(new LoadedServiceInfo(service, fileName, LocalDateTime.now(), provided));
                        logger.log(HOST_NAME, "Đã nạp cấu phần dịch vụ '" + service.getName() + "' v" + service.getVersion()
                                + " từ '" + fileName + "', cung cấp: " + String.join(", ", provided) + ".");
                    } catch (Throwable ex) {
                        logger.log(HOST_NAME, "Lỗi khởi tạo dịch vụ '" + type.getName() + "' trong '" + fileName + "': " + describe(ex));
                    }
                }
            }

            // 5. PHA 2 - tính năng (IToolComponent): khởi tạo, tiêm logger, nối phụ thuộc
            for (Map.Entry<String, List<String>> entry : classesByFile.entrySet()) {
                String fileName = entry.getKey();
                for (Class<?> type : findImplementations(loader, entry.getValue(), IToolComponent.class, fileName)) {
                    try {
                        IToolComponent component = (IToolComponent) newInstance(type);

                        if (newTools.stream().anyMatch(p -> p.getInstance().getId().equals(component.getId()))) {
                            logger.log(HOST_NAME, "Bỏ qua '" + type.getName() + "' trong '" + fileName + "': trùng Id '" + component.getId() + "'.");
                            continue;
                        }

                        // Tiêm Required Interface ghi nhật ký
                        component.initialize(logger);

                        // Tiêm Required Interface sổ đăng ký -> tính năng lấy cấu phần dịch vụ dùng chung
                        List<DependencyStatus> dependencies = new ArrayList<>();
                        if (component instanceof IRequiresServices consumer) {
                            consumer.resolveServices(registry);
                            for (Class<?> required : consumer.getRequiredServices()) {
                                Object provider = registry.resolveRaw(required);
                                IServiceComponent sp = provider instanceof IServiceComponent s ? s : null;
                                dependencies.add(new DependencyStatus(required.getSimpleName(), sp != null, sp != null ? sp.getName() : null));
                                newServices.stream()
                                        .filter(s -> s.getInstance() == provider)
                                        .findFirst()
                                        .ifPresent(s -> s.getUsedBy().add(component.getName()));
                            }

                            List<String> missing = dependencies.stream().filter(d -> !d.isAvailable())
                                    .map(DependencyStatus::getInterfaceName).toList();
                            logger.log(HOST_NAME, missing.isEmpty()
                                    ? "'" + component.getName() + "' đã nối với dịch vụ dùng chung: "
                                      + String.join(", ", dependencies.stream().map(DependencyStatus::getInterfaceName).toList()) + "."
                                    : "CẢNH BÁO: '" + component.getName() + "' thiếu cấu phần phụ thuộc: " + String.join(", ", missing) + ".");
                        }

                        newTools.add(new LoadedPluginInfo(component, fileName, LocalDateTime.now(), dependencies));
                        logger.log(HOST_NAME, "Đã nạp tính năng '" + component.getName() + "' v" + component.getVersion() + " từ '" + fileName + "'.");
                    } catch (Throwable ex) {
                        logger.log(HOST_NAME, "Lỗi khởi tạo '" + type.getName() + "' trong '" + fileName + "': " + describe(ex));
                    }
                }
            }

            for (String fileName : classesByFile.keySet()) {
                boolean used = newTools.stream().anyMatch(t -> t.getFileName().equals(fileName))
                        || newServices.stream().anyMatch(s -> s.getFileName().equals(fileName));
                if (!used) {
                    logger.log(HOST_NAME, "Bỏ qua '" + fileName + "': không chứa cấu phần hợp lệ (IToolComponent/IServiceComponent).");
                }
            }

            classLoader = loader;
            plugins = newTools;
            services = newServices;
            logger.log(HOST_NAME, "Hoàn tất nạp: " + newTools.size() + " tính năng, " + newServices.size() + " cấu phần dịch vụ dùng chung.");
        }
    }

    private List<Path> listJarFiles() {
        List<Path> result = new ArrayList<>();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(pluginDirectory, "*.jar")) {
            ds.forEach(result::add);
        } catch (IOException e) {
            logger.log(HOST_NAME, "Không đọc được thư mục plugins/: " + e.getMessage());
        }
        result.sort(null);
        return result;
    }

    /** Giải nén các file .class của một .jar (đang nằm trong bộ nhớ) thành map tên lớp → bytecode. */
    private static Map<String, byte[]> readJarIntoMemory(byte[] jarBytes) throws IOException {
        Map<String, byte[]> map = new LinkedHashMap<>();
        try (JarInputStream jis = new JarInputStream(new ByteArrayInputStream(jarBytes))) {
            JarEntry entry;
            while ((entry = jis.getNextJarEntry()) != null) {
                String name = entry.getName();
                if (!entry.isDirectory() && name.endsWith(".class") && !name.endsWith("module-info.class")) {
                    String className = name.substring(0, name.length() - ".class".length()).replace('/', '.');
                    map.put(className, jis.readAllBytes());
                }
            }
        }
        return map;
    }

    /** Reflection: lớp public, non-abstract, không phải interface, cài đặt {@code contract}. */
    private List<Class<?>> findImplementations(ClassLoader loader, List<String> classNames, Class<?> contract, String fileName) {
        List<Class<?>> result = new ArrayList<>();
        for (String name : classNames) {
            try {
                Class<?> c = Class.forName(name, false, loader);
                int mod = c.getModifiers();
                if (Modifier.isPublic(mod) && !Modifier.isAbstract(mod) && !c.isInterface() && contract.isAssignableFrom(c)) {
                    result.add(c);
                }
            } catch (Throwable ex) {
                logger.log(HOST_NAME, "Không nạp được lớp '" + name + "' trong '" + fileName + "': " + describe(ex));
            }
        }
        return result;
    }

    private static Object newInstance(Class<?> type) throws Throwable {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** Interface nghiệp vụ (gói core.contracts) mà cấu phần dịch vụ cài đặt, trừ các interface khung. */
    private static Set<Class<?>> getContractInterfaces(Class<?> type) {
        Set<Class<?>> result = new LinkedHashSet<>();
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            collectInterfaces(c, result);
        }
        result.removeIf(i -> !i.getPackageName().equals(IServiceComponent.class.getPackageName())
                || i == IServiceComponent.class || i == IToolComponent.class || i == IRequiresServices.class);
        return result;
    }

    private static void collectInterfaces(Class<?> c, Set<Class<?>> acc) {
        for (Class<?> i : c.getInterfaces()) {
            if (acc.add(i)) collectInterfaces(i, acc);
        }
    }

    private static String describe(Throwable ex) {
        return ex.getClass().getSimpleName() + (ex.getMessage() != null ? " - " + ex.getMessage() : "");
    }
}
