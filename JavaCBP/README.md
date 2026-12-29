# JavaCBP – Máy tính & Chuyển đổi đơn vị (Lập trình Hướng Cấu Phần · Java Spring Boot)

Ứng dụng **Spring Boot 3 + Thymeleaf (Java 17, Maven multi-module)** minh họa **Lập trình hướng cấu phần (Component-Based Programming - CBP)** với kiến trúc **Plugin động (`.jar`)** và **tái sử dụng cấu phần lúc chạy**.

## Cấu trúc dự án

```text
JavaCBP/
├── pom.xml                                  # Maven parent (Java 17, Spring Boot 3.4)
├── core-contracts/                          # Hợp đồng giao tiếp (chỉ chứa Interface & DTO)
├── app-host/                                # Container + Web UI (Spring Boot MVC + Thymeleaf)
│   └── plugins/                             # Thư mục chứa các file .jar plugin lúc runtime
├── plugins/
│   ├── plugin-tax-engine/                   # Cấu phần dịch vụ dùng chung (ITaxEngine)
│   ├── plugin-exchange-rate/                # Cấu phần dịch vụ dùng chung (IExchangeRateService)
│   ├── plugin-length-converter/             # Tính năng độc lập
│   ├── plugin-currency-converter/           # Tính năng (dùng lại ExchangeRate)
│   ├── plugin-tax-calculator/               # Tính năng (dùng lại TaxEngine)
│   ├── plugin-salary-calculator/            # Tính năng Lương Gross → Net (dùng lại TaxEngine)
│   └── plugin-foreign-salary/               # Tính năng Lương ngoại tệ (ghép ExchangeRate + TaxEngine)
└── scripts/
    ├── copy-plugins.ps1                     # Script PowerShell hỗ trợ build & chép .jar
    └── copy-plugins.sh                      # Script Bash cho Linux/macOS
```

## Các nguyên lý Hướng Cấu Phần được đảm bảo

1. **Tách biệt tuyệt đối (Strict Decoupling):**
   - `app-host/pom.xml` **chỉ** khai báo phụ thuộc `core-contracts`, tuyệt đối không tham chiếu bất kỳ module `plugin-*` nào.
2. **Giao diện 2 chiều (Ball-and-Socket):**
   - **Provided (`○─`):** `IToolComponent` (5 tính năng) và `IServiceComponent` / `ITaxEngine` / `IExchangeRateService` (2 dịch vụ).
   - **Required (`─⊂`):** `IComponentLogger` và `IComponentRegistry` do Host cài đặt và tiêm ngược vào plugin.
3. **Nạp nóng không khóa file (Hot-Swap Safe):**
   - Không dùng `URLClassLoader` trực tiếp trên file (vì sẽ giữ file `.jar` mở và khóa file trên Windows).
   - `PluginManager` đọc toàn bộ byte của `.jar` vào RAM (`Files.readAllBytes` + `JarInputStream`), đóng file ngay rồi nạp qua `PluginClassLoader` riêng. Khi bấm **Reload Plugins**, Host bỏ tham chiếu tới `PluginClassLoader` cũ để GC thu gom.
4. **Tránh xung đột định danh kiểu (Type Identity Isolation):**
   - Mọi plugin khai báo `core-contracts` với `<scope>provided</scope>` (không đóng gói kèm `core/contracts/*.class` vào `.jar`).
   - `PluginClassLoader.loadClass()` luôn ủy quyền gói `core.contracts.*` về ClassLoader của Host.
5. **Tái sử dụng cấu phần lúc runtime:**

```mermaid
flowchart LR
    A["Tính thuế TNCN"] -->|"ITaxEngine"| T["Cấu phần TaxEngine"]
    B["Lương Gross → Net"] -->|"ITaxEngine"| T
    D["Lương ngoại tệ → VNĐ"] -->|"ITaxEngine"| T
    D -->|"IExchangeRateService"| R["Cấu phần ExchangeRate"]
    C["Chuyển đổi tiền tệ"] -->|"IExchangeRateService"| R
```

---

## Yêu cầu môi trường
- **JDK 17** trở lên (`java -version`)
- **Apache Maven 3.8+** (`mvn -v`)

## Cách build & chạy

Mở terminal / PowerShell tại thư mục `JavaCBP`:

```powershell
# 1. Build và cài đặt toàn bộ module vào local Maven repo
mvn clean install -DskipTests

# 2. Chạy Web Host (mặc định tại cổng 8080)
mvn -pl app-host spring-boot:run
```

*(Hoặc chạy trực tiếp bằng file JAR từ thư mục `app-host`: `cd app-host && java -jar target/app-host.jar`)*

Mở trình duyệt truy cập **http://localhost:8080**. Lúc đầu thư mục `app-host/plugins/` trống nên trang hiển thị `0 tính năng · 0 dịch vụ dùng chung`.

---

## Kịch bản demo cắm nóng & tái sử dụng cấu phần

Giữ nguyên cửa sổ server đang chạy, mở cửa sổ PowerShell thứ 2 tại thư mục `JavaCBP`:

### 1. Nạp nhanh toàn bộ 7 cấu phần
```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\copy-plugins.ps1 -NoBuild
```
*(Hoặc tự chép từng file `plugins\plugin-*\target\plugin-*.jar` vào `app-host\plugins\` bằng File Explorer).*

Bấm **"⟳ Nạp lại cấu phần (Reload Plugins)"** trên trình duyệt:
- Xuất hiện **5 tính năng** và **2 cấu phần dịch vụ dùng chung**.
- `TaxEngine` hiển thị **Được dùng bởi 3 tính năng**; `ExchangeRate` hiển thị **Được dùng bởi 2 tính năng**.

### 2. Chứng minh tái sử dụng cùng 1 thể hiện & tháo nóng
1. Chọn thực thi *Tính thuế TNCN*, sau đó thực thi *Tính lương Gross → Net*: trong bảng **Nhật ký hệ thống**, cả hai đều được phục vụ bởi **cùng một mã thể hiện** `[#xxxxxx]` của `TaxEngine` với số lần gọi tăng dần.
2. **Tháo nóng dịch vụ dùng chung** khi server đang chạy:
   ```powershell
   del app-host\plugins\plugin-tax-engine.jar
   ```
   Bấm **Reload Plugins** → cả 3 tính năng phụ thuộc vào thuế đồng loạt chuyển sang **`✘ ITaxEngine`** và báo thiếu cấu phần phụ thuộc (các tính năng còn lại vẫn chạy bình thường).
3. **Cắm nóng trở lại:**
   ```powershell
   .\scripts\copy-plugins.ps1 -Plugins tax-engine -NoBuild
   ```
   Bấm **Reload Plugins** → cả 3 tính năng tự động nối lại **`✔ ITaxEngine`**.
