package apphost;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Điểm khởi động App.Host (Container). Các dịch vụ HostLoggerService, PluginManager là Spring bean Singleton.
 * PluginManager tự nạp plugin ngay khi ứng dụng khởi động (@PostConstruct).
 */
@SpringBootApplication
public class AppHostApplication {

    public static void main(String[] args) {
        SpringApplication.run(AppHostApplication.class, args);
    }
}
