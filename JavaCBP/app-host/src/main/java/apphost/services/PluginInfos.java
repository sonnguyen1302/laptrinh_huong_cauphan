package apphost.services;

import core.contracts.IServiceComponent;
import core.contracts.IToolComponent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Các lớp thông tin cấu phần đã nạp (dùng cho giao diện). */
public final class PluginInfos {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private PluginInfos() {
    }

    /** Trạng thái một phụ thuộc của tính năng. */
    public static class DependencyStatus {
        private final String interfaceName;
        private final boolean available;
        private final String providerName;

        public DependencyStatus(String interfaceName, boolean available, String providerName) {
            this.interfaceName = interfaceName;
            this.available = available;
            this.providerName = providerName;
        }

        public String getInterfaceName() { return interfaceName; }
        public boolean isAvailable() { return available; }
        public String getProviderName() { return providerName; }
    }

    /** Tính năng (có giao diện) đã nạp. */
    public static class LoadedPluginInfo {
        private final IToolComponent instance;
        private final String fileName;
        private final LocalDateTime loadedAt;
        private final List<DependencyStatus> dependencies;

        public LoadedPluginInfo(IToolComponent instance, String fileName, LocalDateTime loadedAt,
                                List<DependencyStatus> dependencies) {
            this.instance = instance;
            this.fileName = fileName;
            this.loadedAt = loadedAt;
            this.dependencies = dependencies;
        }

        public IToolComponent getInstance() { return instance; }
        public String getFileName() { return fileName; }
        public LocalDateTime getLoadedAt() { return loadedAt; }
        public String getLoadedAtText() { return loadedAt.format(TIME); }

        /** Các cấu phần dịch vụ mà tính năng này tái sử dụng. */
        public List<DependencyStatus> getDependencies() { return dependencies; }

        /** Có phụ thuộc dịch vụ nào chưa được nạp hay không. */
        public boolean isMissingDependencies() {
            return dependencies != null && dependencies.stream().anyMatch(d -> !d.isAvailable());
        }
    }

    /** Cấu phần dịch vụ dùng chung đã nạp. */
    public static class LoadedServiceInfo {
        private final IServiceComponent instance;
        private final String fileName;
        private final LocalDateTime loadedAt;
        private final List<String> providedInterfaces;
        private final List<String> usedBy = new ArrayList<>();

        public LoadedServiceInfo(IServiceComponent instance, String fileName, LocalDateTime loadedAt,
                                 List<String> providedInterfaces) {
            this.instance = instance;
            this.fileName = fileName;
            this.loadedAt = loadedAt;
            this.providedInterfaces = providedInterfaces;
        }

        public IServiceComponent getInstance() { return instance; }
        public String getFileName() { return fileName; }
        public LocalDateTime getLoadedAt() { return loadedAt; }
        public String getLoadedAtText() { return loadedAt.format(TIME); }

        /** Các interface nghiệp vụ mà cấu phần cung cấp (VD: ITaxEngine). */
        public List<String> getProvidedInterfaces() { return providedInterfaces; }

        /** Tên các tính năng đang tái sử dụng cấu phần này. */
        public List<String> getUsedBy() { return usedBy; }
    }
}
