# BÁO CÁO KỸ THUẬT & MÔ TẢ DỰ ÁN
## MÔN HỌC: LẬP TRÌNH HƯỚNG CẤU PHẦN (COMPONENT-BASED PROGRAMMING)

**Tên đề tài:** Ứng dụng Web "Công cụ Tính toán & Chuyển đổi – Hệ thống cấu phần tính toán động"  
**Mã dự án:** `JavaCBP` (`demo.cbp:javacbp:1.0.0`)  
**Công nghệ nền tảng:** Java 17 · Spring Boot 3.4.1 · Thymeleaf · Apache Maven Multi-Module  

---

## PHẦN 1: TỔNG QUAN DỰ ÁN & KIẾN TRÚC HƯỚNG CẤU PHẦN

### 1.1. Giới thiệu bài toán & Mục tiêu dự án

Trong mô hình phần mềm nguyên khối (Monolithic), tầng giao diện và toàn bộ lớp xử lý nghiệp vụ thường bị liên kết cứng ngay từ thời điểm biên dịch; mỗi khi bổ sung tính năng hoặc thay đổi quy tắc dùng chung (như biểu thuế, tỷ giá), hệ thống buộc phải biên dịch và khởi động lại toàn bộ. **Lập trình Hướng Cấu Phần (Component-Based Programming – CBP)** khắc phục hạn chế này bằng cách phân rã phần mềm thành các gói nhị phân độc lập (`.jar`), giao tiếp với khung chứa (Host/Container) và với nhau hoàn toàn qua các hợp đồng giao diện (interface contracts).

Dự án **`JavaCBP`** xây dựng ứng dụng Web **"Công cụ Tính toán & Chuyển đổi – Hệ thống cấu phần tính toán động"** cho 5 bài toán: đổi độ dài, đổi tiền tệ, tính thuế thu nhập cá nhân (TNCN), tính lương Gross → Net nội tệ và tính lương ngoại tệ → VNĐ. Phần nhân `app-host` hoàn toàn không chứa công thức nghiệp vụ: khi thư mục `plugins/` trống, hệ thống chạy ổn định ở trạng thái `0 tính năng đang nạp` và chỉ nạp động các công cụ từ các tệp `.jar` có mặt lúc chạy (runtime).

Bài toán này được chọn để minh họa CBP vì bốn lý do cốt lõi:
1. **Phân rã nghiệp vụ độc lập:** Mỗi công cụ có đầu vào, công thức, bảng tham chiếu và đầu ra riêng biệt, dễ đóng gói thành từng tệp `.jar` hộp đen.
2. **Tái sử dụng dịch vụ nền tảng rõ nét:** Biểu thuế TNCN 7 bậc được chia sẻ giữa 3 công cụ tính thuế và lương; bảng tỷ giá được chia sẻ giữa 2 công cụ đổi tiền và lương ngoại tệ, giúp phân tách rõ **Cấu phần dịch vụ dùng chung (Service Components)** và **Cấu phần tính năng (Tool Components)**.
3. **Dễ kiểm chứng cắm nóng (Hot-Swap):** Có thể chép thêm, nâng cấp hoặc xóa tệp `plugin-*.jar` ngay khi máy chủ đang chạy rồi nhấn nút **"Nạp lại tính năng"** để cập nhật tức thì không cần tắt JVM.
4. **Suy giảm nhẹ nhàng (Graceful Degradation):** Khi gỡ nóng một dịch vụ dùng chung, Host và các tính năng độc lập vẫn chạy bình thường, còn tính năng phụ thuộc tự động hiển thị cảnh báo thiếu dịch vụ an toàn.

---

### 1.2. Công nghệ & Công cụ sử dụng

Dự án không phụ thuộc vào các thư viện plugin bên thứ ba (như OSGi hay PF4J) mà tự hiện thực hóa bộ nạp cấu phần trên nền tảng JDK 17 chuẩn kết hợp Spring Boot, giúp làm sáng tỏ bản chất kỹ thuật của CBP ở mức máy ảo Java.

| Công nghệ / Thư viện | Phiên bản thực tế trong `pom.xml` | Vai trò trong kiến trúc Hướng Cấu Phần (CBP) |
| :--- | :--- | :--- |
| **Java SE (JDK)** | `17` (`<java.version>17</java.version>`) | Ngôn ngữ cốt lõi; cung cấp `record` (`TaxResult`, `HighlightStat`, `ResultView`), `BigDecimal` cho tính toán tài chính chính xác và API Reflection / `ClassLoader`. |
| **Spring Boot Starter Parent** | `3.4.1` | Quản lý đồng bộ phiên bản thư viện và mã hóa `UTF-8` cho toàn bộ dự án đa module `demo.cbp:javacbp`. |
| **Spring Boot Starter Web** | `3.4.1` (kế thừa từ Parent) | Vận hành máy chủ nhúng Tomcat (cổng `8080`) và tầng điều khiển MVC (`HomeController`) của khung chứa `app-host`. |
| **Spring Boot Starter Thymeleaf** | `3.4.1` (kế thừa từ Parent) | Kết xuất giao diện động (`home.html`), tự sinh biểu mẫu từ `List<InputField>`, hướng dẫn `CalculationGuide` và bảng diễn giải kết quả. |
| **Apache Maven Multi-Module** | POM Model `4.0.0` (Maven `3.8+`) | Tách biệt quá trình biên dịch của 9 module; cưỡng chế cô lập mã nguồn bằng `<scope>provided</scope>` đối với gói `core-contracts`. |
| **JVM Custom ClassLoader & Jar API** | Chuẩn JDK 17 (`ClassLoader`, `JarInputStream`, `Files.readAllBytes`) | Hiện thực `PluginClassLoader` và `PluginManager` đọc trọn bytecode từ `.jar` vào RAM, tránh khóa tệp trên hệ điều hành và hỗ trợ GC gỡ lớp cũ. |
| **HTML5 / CSS3 & Be Vietnam Pro** | Tĩnh nội bộ (`/css/site.css`) | Dựng bố cục 2 khu vực (thanh chọn tính năng bên trái, vùng giải thích & thực thi bên phải) và huy hiệu cảnh báo phụ thuộc. |
| **PowerShell & Bash Scripts** | `copy-plugins.ps1` / `copy-plugins.sh` | Hỗ trợ đóng gói nhanh, sao chép từng phần hoặc dọn sạch các gói `plugin-*.jar` trong `app-host/plugins/` khi trình diễn cắm nóng. |

---

### 1.3. Cấu trúc dự án & Phân rã cấu phần

Mã nguồn dự án `JavaCBP` gồm 1 dự án cha và 9 module con được tổ chức tách bạch giữa hợp đồng giao tiếp, khung chứa Web và các cấu phần nghiệp vụ:

```text
JavaCBP/
├── pom.xml                                        # Maven Parent POM (Java 17, Spring Boot 3.4.1)
├── core-contracts/                                # Hợp đồng giao tiếp (chỉ chứa Interface & DTO)
│   └── src/main/java/core/contracts/
│       ├── IToolComponent.java                    # Provided Interface của cấu phần tính năng có UI
│       ├── IServiceComponent.java                 # Provided Interface đánh dấu cấu phần dịch vụ ngầm
│       ├── ITaxEngine.java                        # Provided Interface nghiệp vụ tính thuế TNCN 7 bậc
│       ├── IExchangeRateService.java              # Provided Interface nghiệp vụ tỷ giá & đổi tiền
│       ├── IRequiresServices.java                 # Interface khai báo và nhận kết nối dịch vụ phụ thuộc
│       ├── IComponentLogger.java                  # Required Interface ghi nhật ký về Host
│       ├── IComponentRegistry.java                # Required Interface tra cứu dịch vụ dùng chung
│       ├── InputField.java                        # DTO đặc tả ô nhập liệu động
│       ├── CalculationGuide.java                  # DTO đặc tả công thức, định mức & bảng tham chiếu
│       └── TaxResult.java                         # Record kết quả tính thuế TNCN
├── app-host/                                      # Khung chứa Container & Giao diện Web (cổng 8080)
│   ├── plugins/                                   # Thư mục nạp động các tệp plugin-*.jar lúc chạy
│   └── src/main/
│       ├── java/apphost/
│       │   ├── AppHostApplication.java            # Điểm khởi chạy Spring Boot
│       │   ├── controllers/HomeController.java    # Điều phối HTTP (/, /reload, /execute, /clear-logs)
│       │   └── services/                          # PluginManager, PluginClassLoader, ComponentRegistry,
│       │                                          # HostLoggerService, LogEntry, PluginInfos
│       └── resources/
│           ├── application.properties             # Cấu hình cổng 8080, cbp.plugins-dir=plugins
│           ├── static/css/site.css                # Giao diện 2 cột trực quan
│           └── templates/home.html                # Template Thymeleaf tự sinh UI theo cấu phần
├── plugins/                                       # 7 module cấu phần độc lập (scope provided)
│   ├── plugin-tax-engine/                         # Dịch vụ dùng chung: TaxEngineComponent (v1.0.0)
│   ├── plugin-exchange-rate/                      # Dịch vụ dùng chung: ExchangeRateComponent (v1.0.0)
│   ├── plugin-length-converter/                   # Tính năng 1: LengthConverterComponent (v1.0.0)
│   ├── plugin-currency-converter/                 # Tính năng 2: CurrencyConverterComponent (v2.0.0)
│   ├── plugin-tax-calculator/                     # Tính năng 3: TaxCalculatorComponent (v2.0.0)
│   ├── plugin-salary-calculator/                  # Tính năng 4: SalaryCalculatorComponent (v1.0.0)
│   └── plugin-foreign-salary/                     # Tính năng 5: ForeignSalaryComponent (v1.0.0)
└── scripts/                                       # Kịch bản copy-plugins.ps1 & copy-plugins.sh
```

Bảng phân loại toàn bộ 9 module trong kiến trúc hệ thống:

| Phân nhóm kiến trúc | Module (`artifactId`) | Tệp đóng gói | Lớp chính / Thành phần cốt lõi | Vai trò trong kiến trúc CBP |
| :--- | :--- | :--- | :--- | :--- |
| **Hợp đồng giao tiếp** | `core-contracts` | `core-contracts.jar` | 7 Interface & 3 DTO/Record (`core.contracts.*`) | Định nghĩa hợp đồng giao tiếp hai chiều; không chứa bất kỳ logic nghiệp vụ nào. |
| **Khung chứa (Host)** | `app-host` | `app-host.jar` | `PluginManager`, `PluginClassLoader`, `ComponentRegistry`, `HomeController` | Quét và nạp `.jar` từ RAM, tiêm giao diện yêu cầu, nối phụ thuộc dịch vụ và kết xuất Web UI. |
| **Service Component** | `plugin-tax-engine` | `plugin-tax-engine.jar` | `TaxEngineComponent` (`v1.0.0`) | Dịch vụ chạy ngầm cung cấp biểu thuế TNCN lũy tiến 7 bậc và giảm trừ gia cảnh qua `ITaxEngine`. |
| **Service Component** | `plugin-exchange-rate` | `plugin-exchange-rate.jar` | `ExchangeRateComponent` (`v1.0.0`) | Dịch vụ chạy ngầm cung cấp tỷ giá cố định và quy đổi `VND`, `USD`, `EUR`, `JPY` qua `IExchangeRateService`. |
| **Tool Component** | `plugin-length-converter` | `plugin-length-converter.jar` | `LengthConverterComponent` (`v1.0.0`) | Tính năng chuyển đổi độ dài độc lập (hệ mét và Anh – Mỹ), không phụ thuộc dịch vụ ngoài. |
| **Tool Component** | `plugin-currency-converter` | `plugin-currency-converter.jar` | `CurrencyConverterComponent` (`v2.0.0`) | Tính năng chuyển đổi tiền tệ hai chiều, tái sử dụng `IExchangeRateService`. |
| **Tool Component** | `plugin-tax-calculator` | `plugin-tax-calculator.jar` | `TaxCalculatorComponent` (`v2.0.0`) | Tính năng tính thuế TNCN tháng, tái sử dụng `ITaxEngine`. |
| **Tool Component** | `plugin-salary-calculator` | `plugin-salary-calculator.jar` | `SalaryCalculatorComponent` (`v1.0.0`) | Tính năng tính lương Gross → Net (trừ bảo hiểm 10,5%), tái sử dụng `ITaxEngine`. |
| **Tool Component** | `plugin-foreign-salary` | `plugin-foreign-salary.jar` | `ForeignSalaryComponent` (`v1.0.0`) | Tính năng tính lương ngoại tệ → VNĐ, tổ hợp cả `IExchangeRateService` và `ITaxEngine`. |

**Sơ đồ kiến trúc tổng thể của hệ thống `JavaCBP`:**

```mermaid
flowchart TB
    subgraph HOST["Khung chứa App.Host (Spring Boot MVC + Thymeleaf)"]
        UI["Giao diện Web (home.html)"] --> HC["HomeController (/, /reload, /execute)"]
        HC --> PM["PluginManager (Nạp động 2 pha)"]
        PM --> CR["ComponentRegistry (IComponentRegistry)"]
        PM --> HL["HostLoggerService (IComponentLogger)"]
    end

    subgraph CONTRACTS["Hợp đồng giao tiếp Core.Contracts (Host ClassLoader)"]
        ITC["IToolComponent + InputField + CalculationGuide"]
        ISC["IServiceComponent + IRequiresServices"]
        IBIZ["ITaxEngine + TaxResult / IExchangeRateService"]
        IREQ["IComponentLogger / IComponentRegistry"]
    end

    subgraph RUNTIME["Không gian nạp động trong RAM (PluginClassLoader - plugins/*.jar)"]
        SVC["Cấu phần Dịch vụ (plugin-tax-engine, plugin-exchange-rate)"]
        TOOL["5 Cấu phần Tính năng (length, currency, tax, salary, foreign)"]
    end

    HOST -->|"Chỉ phụ thuộc lúc biên dịch"| CONTRACTS
    PM -.->|"Đọc byte[] vào RAM & Khởi tạo qua Reflection"| RUNTIME
    SVC -.->|"Cài đặt (scope=provided)"| ISC
    SVC -.->|"Cài đặt (scope=provided)"| IBIZ
    TOOL -.->|"Cài đặt (scope=provided)"| ITC
    HL -.->|"Tiêm qua initialize()"| SVC
    HL -.->|"Tiêm qua initialize()"| TOOL
    CR -.->|"Tiêm qua resolveServices()"| TOOL
```

**Sơ đồ phụ thuộc và tái sử dụng giữa các cấu phần lúc chạy (qua Interface):**

```mermaid
flowchart LR
    subgraph TOOLS["Nhóm Cấu phần Tính năng (IToolComponent)"]
        T1["Chuyển đổi độ dài (LengthConverterComponent)"]
        T2["Chuyển đổi tiền tệ (CurrencyConverterComponent)"]
        T3["Tính thuế TNCN (TaxCalculatorComponent)"]
        T4["Tính lương Gross -> Net (SalaryCalculatorComponent)"]
        T5["Lương ngoại tệ -> VNĐ (ForeignSalaryComponent)"]
    end

    subgraph INTERFACES["Giao diện Nghiệp vụ (core.contracts)"]
        IRATE(("IExchangeRateService"))
        ITAX(("ITaxEngine"))
    end

    subgraph SERVICES["Nhóm Cấu phần Dịch vụ (IServiceComponent)"]
        S1["Dịch vụ tỷ giá (ExchangeRateComponent)"]
        S2["Bộ máy tính thuế (TaxEngineComponent)"]
    end

    T2 -->|"resolve & gọi"| IRATE
    T5 -->|"resolve & gọi"| IRATE
    T3 -->|"resolve & gọi"| ITAX
    T4 -->|"resolve & gọi"| ITAX
    T5 -->|"resolve & gọi"| ITAX

    IRATE ---|"Cài đặt bởi"| S1
    ITAX ---|"Cài đặt bởi"| S2
```

---

### 1.4. Phân tích các nguyên lý Lập trình Hướng Cấu Phần được áp dụng

#### 1.4.1. Tính hộp đen & Tách biệt tuyệt đối (Strict Decoupling)
Mỗi cấu phần trong dự án hoạt động như một hộp đen khép kín, hoàn toàn không biết tới lớp cài đặt của khung chứa hay của cấu phần khác. Trong `app-host/pom.xml`, Host chỉ khai báo phụ thuộc vào `demo.cbp:core-contracts`, `spring-boot-starter-web` và `spring-boot-starter-thymeleaf`, tuyệt đối không tham chiếu bất kỳ module `plugin-*` nào. Tương tự, cả 7 tệp `plugins/plugin-*/pom.xml` chỉ phụ thuộc duy nhất vào `core-contracts` mà không liên kết chéo sang nhau.

Tại tầng trình diễn, `HomeController` và `home.html` không chứa bất kỳ câu lệnh điều kiện nào kiểm tra tên tính năng cụ thể. Mọi thành phần giao diện đều được sinh tự động từ dữ liệu mô tả của hợp đồng `IToolComponent`: danh sách ô nhập được dựng từ `getInputFields()` (thông qua DTO `InputField` với `key`, `label`, `fieldType`, `defaultValue`, `options`, `unit`, `placeholder`); phần thuyết minh quy tắc, thẻ thông số (`HighlightStat`) và bảng tra cứu được dựng từ `getCalculationGuide()` (`CalculationGuide`); chuỗi kết quả từ `execute()` theo quy ước `"Nhãn 1: Giá trị 1 | Nhãn 2: Giá trị 2 (ghi chú)"` được `HomeController.parseResultView()` tự động bóc tách thành thẻ kết quả chính và bảng `"Diễn giải chi tiết từng khoản"`. Nhờ đó, hệ thống có thể tiếp nhận bất kỳ cấu phần `.jar` mới nào trong tương lai mà không phải sửa một dòng mã của Host.

#### 1.4.2. Giao diện hai chiều (Provided & Required Interfaces / Ball-and-Socket)
Dự án hiện thực hóa đầy đủ mô hình giao tiếp hai chiều **Đầu tròn – Ổ cắm (Ball-and-Socket)** trong gói `core.contracts`:
- **Provided Interfaces (Giao diện cung cấp – Ball `○─`, do Plugin cài đặt):**
  - `IToolComponent`: Hợp đồng cung cấp cho Host gồm `getId()`, `getName()`, `getVersion()`, `getDescription()`, `initialize()`, `getInputFields()`, `execute()` và phương thức mặc định `getCalculationGuide()` (trả về `null` để tương thích ngược với các gói `.jar` cũ).
  - `IServiceComponent`: Hợp đồng đánh dấu cấu phần dịch vụ chạy ngầm không giao diện.
  - `ITaxEngine` và `IExchangeRateService`: Hợp đồng dịch vụ nghiệp vụ phơi bày phép tính thuế và tỷ giá cho các cấu phần khác sử dụng.
- **Required Interfaces (Giao diện yêu cầu – Socket `─⊂`, do Host cài đặt và tiêm vào Plugin):**
  - `IComponentLogger`: Được Host cài đặt tại `HostLoggerService` (lưu an toàn đa luồng tối đa 50 dòng `LogEntry` trong bộ nhớ) và tiêm vào mọi cấu phần qua hàm `initialize(IComponentLogger logger)`.
  - `IComponentRegistry`: Được Host cài đặt tại `ComponentRegistry`. Những cấu phần tính năng cài đặt thêm `IRequiresServices` sẽ khai báo danh sách giao diện cần dùng ở `getRequiredServices()` và nhận sổ đăng ký do Host tiêm vào qua `resolveServices(IComponentRegistry registry)` để tự tra cứu dịch vụ.

#### 1.4.3. Nạp động & Cắm nóng an toàn (Dynamic Loading & Hot-Swap Safe)
Nếu sử dụng `URLClassLoader` truyền thống của Java để mở trực tiếp tệp `.jar` trên đĩa, hệ điều hành (nhất là Windows) sẽ khóa tệp, ngăn cản việc xóa hoặc ghi đè tệp khi máy chủ đang chạy. `PluginManager` và `PluginClassLoader` giải quyết triệt để vấn đề này qua ba kỹ thuật:
1. **Đọc trọn tệp vào RAM không khóa đĩa:** `PluginManager.loadPlugins()` gọi `Files.readAllBytes(file)` để đọc toàn bộ nội dung `.jar` vào mảng byte rồi đóng tệp ngay lập tức, sau đó giải nén các mục `.class` bằng `JarInputStream(new ByteArrayInputStream(jarBytes))` vào bảng băm `Map<String, byte[]> allClassBytes`.
2. **Khởi tạo 2 pha chống phụ thuộc thứ tự tệp:** **Pha 1** quét và khởi tạo toàn bộ `IServiceComponent`, dùng Reflection (`getContractInterfaces`) trích xuất các giao diện nghiệp vụ và đăng ký vào `ComponentRegistry`. **Pha 2** mới khởi tạo các `IToolComponent` và gọi `resolveServices(registry)`, đảm bảo dịch vụ luôn sẵn sàng bất kể thứ tự tên tệp `.jar`.
3. **Thu hồi bộ nạp cũ khi Reload:** Khi người dùng nhấn **"Nạp lại tính năng"** (`POST /reload`), `PluginManager` hủy mọi tham chiếu tới danh sách `plugins`, `services` và `classLoader` cũ rồi khởi tạo một `PluginClassLoader` mới (`"PluginContext-" + UUID`), cho phép Garbage Collector thu gom toàn bộ đối tượng và định nghĩa lớp cũ mà không cần tắt server.

#### 1.4.4. Cô lập định danh kiểu (Type Identity Isolation)
Trên JVM, một kiểu dữ liệu lúc chạy được định danh bởi cặp `(ClassLoader, Tên lớp)`. Nếu gói `plugin-*.jar` chứa bản sao các tệp `core/contracts/*.class` và tự nạp chúng bằng `PluginClassLoader`, giao diện `IToolComponent` phía Plugin sẽ khác kiểu với `IToolComponent` phía Host, gây lỗi `ClassCastException`. Hệ thống ngăn chặn xung đột này bằng cơ chế kép:
- Tại toàn bộ 7 tệp `plugins/plugin-*/pom.xml`, phụ thuộc `core-contracts` được gắn `<scope>provided</scope>`, giúp biên dịch hợp lệ nhưng không đóng gói các lớp hợp đồng vào tệp `.jar`.
- Tại `PluginClassLoader.loadClass(String name, boolean resolve)`, mọi yêu cầu nạp lớp có tiền tố `name.startsWith("core.contracts.")` đều bị chặn sớm và ủy quyền bắt buộc về ClassLoader cha của Host (`getParent().loadClass(name)`), trong khi các lớp riêng của plugin được định nghĩa cô lập qua `findClass()` từ mảng `classBytes` trong RAM.

#### 1.4.5. Tái sử dụng cấu phần lúc chạy (Runtime Component Reuse)
Thay vì nhân bản mã nguồn tính thuế hay tỷ giá vào từng tính năng, `ComponentRegistry` ánh xạ mỗi giao diện dịch vụ tới **duy nhất một thể hiện đối tượng** thông qua `services.putIfAbsent(serviceInterface, instance)`. Khi nhiều cấu phần tính năng cùng gọi `registry.resolve(ITaxEngine.class)` hoặc `registry.resolve(IExchangeRateService.class)`, tất cả đều nhận chung một tham chiếu đối tượng đang sống trong RAM. Cả `TaxEngineComponent` và `ExchangeRateComponent` đều gắn mã định danh thể hiện ngẫu nhiên 6 ký tự (`instanceId`) và bộ đếm `AtomicInteger callCount` trong nhật ký phục vụ để chứng minh mọi lời gọi từ các tính năng khác nhau đều hội tụ về cùng một thể hiện dịch vụ duy nhất.

> **[CHÈN ẢNH 1: Giao diện tổng quan hệ thống khi đã nạp đủ 5 tính năng]**
> *Gợi ý nội dung ảnh: Chụp toàn màn hình trang chủ hiển thị thanh tiêu đề, chỉ báo "5 tính năng đang nạp", nút "Nạp lại tính năng" và danh sách 5 tính năng bên trái.*

---

## PHẦN 2: CÁC CẤU PHẦN DỊCH VỤ DÙNG CHUNG (SERVICE COMPONENTS)

Hai cấu phần dịch vụ dưới đây cài đặt `IServiceComponent`, hoạt động ngầm trong `ComponentRegistry` mà không có giao diện riêng trên thanh điều hướng, đóng vai trò nền tảng nghiệp vụ dùng chung cho các tính năng ở Phần 3.

### 2.1. Cấu phần `plugin-tax-engine` (`ITaxEngine`)

- **Đóng gói & Lớp cài đặt:** Module `plugins/plugin-tax-engine` xuất ra tệp `plugin-tax-engine.jar`, chứa lớp `plugin.taxengine.TaxEngineComponent` (`v1.0.0`, tên hiển thị `"Bộ máy tính thuế (TaxEngine)"`).
- **Nhiệm vụ & Giao diện:** Đóng gói tập trung quy tắc giảm trừ gia cảnh và biểu thuế TNCN lũy tiến từng phần 7 bậc. Cấu phần cung cấp hai Provided Interfaces là `IServiceComponent` và `ITaxEngine`, đồng thời nhận tiêm Required Interface `IComponentLogger` qua `initialize()`.
- **Đầu vào, Thuật toán & Đầu ra:** Phương thức `calculate(BigDecimal incomeBeforeTax, int dependents, String callerName)` nhận mức thu nhập tháng trước thuế (VNĐ, không âm), số người phụ thuộc (số nguyên không âm) và tên tính năng gọi. Cấu phần áp dụng mức giảm trừ bản thân `PERSONAL_DEDUCTION = 11.000.000` VNĐ/tháng và người phụ thuộc `DEPENDENT_DEDUCTION_PER_PERSON = 4.400.000` VNĐ/người/tháng để tính thu nhập tính thuế `max(0, incomeBeforeTax - 11.000.000 - dependents × 4.400.000)`, sau đó phân bổ qua 7 ngưỡng `UPPER_BOUNDS` (`5`, `10`, `18`, `32`, `52`, `80` triệu VNĐ và trên `80` triệu) với thuế suất tương ứng `5%`, `10%`, `15%`, `20%`, `25%`, `30%`, `35%`. Kết quả trả về là `record TaxResult(incomeBeforeTax, personalDeduction, dependentDeduction, taxableIncome, tax)`, đồng thời ghi log kèm mã thể hiện `[#instanceId]` và số thứ tự lần gọi.
- **Các tính năng đang tái sử dụng (3 tính năng):** *Tính thuế TNCN* (`plugin-tax-calculator`), *Tính lương Gross → Net* (`plugin-salary-calculator`) và *Lương ngoại tệ → VNĐ* (`plugin-foreign-salary`).

### 2.2. Cấu phần `plugin-exchange-rate` (`IExchangeRateService`)

- **Đóng gói & Lớp cài đặt:** Module `plugins/plugin-exchange-rate` xuất ra tệp `plugin-exchange-rate.jar`, chứa lớp `plugin.exchangerate.ExchangeRateComponent` (`v1.0.0`, tên hiển thị `"Dịch vụ tỷ giá (ExchangeRate)"`).
- **Nhiệm vụ & Giao diện:** Quản lý tập trung danh mục tiền tệ và quy đổi tỷ giá nhất quán trên toàn hệ thống. Cấu phần cung cấp `IServiceComponent` và `IExchangeRateService` (`getSupportedCurrencies`, `getRateNote`, `getRate`, `convert`), đồng thời sử dụng Required Interface `IComponentLogger`.
- **Bảng tỷ giá & Cơ chế quy đổi:** Cấu phần lưu bảng tỷ giá tham chiếu cố định quy về đồng Việt Nam trong `TO_VND`: **`1 VND = 1 VND`**, **`1 USD = 25.000 VND`**, **`1 EUR = 27.000 VND`**, **`1 JPY = 170 VND`**. Phương thức `getRate(from, to)` tính tỷ giá chéo bắc cầu qua VNĐ bằng phép chia `TO_VND.get(from).divide(TO_VND.get(to), 10, RoundingMode.HALF_UP)` với độ chính xác 10 chữ số thập phân (ném `IllegalArgumentException` nếu mã tiền không được hỗ trợ). Phương thức `convert(amount, from, to, callerName)` nhân số tiền với tỷ giá vừa tính, tăng bộ đếm lượt gọi của thể hiện `[#instanceId]` và trả về kết quả `BigDecimal`.
- **Các tính năng đang tái sử dụng (2 tính năng):** *Chuyển đổi tiền tệ* (`plugin-currency-converter`) và *Lương ngoại tệ → VNĐ* (`plugin-foreign-salary`).

---

## PHẦN 3: MÔ TẢ CHI TIẾT TỪNG TÍNH NĂNG

Năm tính năng của hệ thống được sắp xếp theo mức độ liên kết cấu phần tăng dần — từ cấu phần độc lập tự chủ, cấu phần tái sử dụng một dịch vụ đơn lẻ, cho tới cấu phần tổ hợp đa dịch vụ — nhằm làm nổi bật khả năng lắp ghép linh hoạt của kiến trúc CBP.

---

### 3.1. Tính năng 1: Chuyển đổi độ dài (`plugin-length-converter`) – *Cấu phần tính năng độc lập*

#### a. Giới thiệu & Mục đích minh họa CBP
Tính năng **Chuyển đổi độ dài** (`id = "length-converter"`, tên hiển thị `"Chuyển đổi độ dài"`, `v1.0.0`) quy đổi chính xác giữa các đơn vị hệ mét (`m`, `km`, `cm`) và hệ Anh – Mỹ (`inch`, `ft`). Đây là cấu phần tính năng khép kín cơ sở (self-contained component), chứng minh cách `app-host` nạp động một tệp `.jar` tự chủ, tự sinh biểu mẫu, hiển thị công thức cùng bảng tham chiếu và thực thi nghiệp vụ qua hợp đồng `IToolComponent` mà không phụ thuộc dịch vụ ngoài.

#### b. Các cấu phần & Giao diện tham gia

| Thành phần | Chi tiết trong mã nguồn |
| :--- | :--- |
| **Module / Tệp `.jar`** | `plugins/plugin-length-converter` → `plugin-length-converter.jar` |
| **Lớp cài đặt** | `plugin.lengthconverter.LengthConverterComponent` (`v1.0.0`) |
| **Provided Interface** | `core.contracts.IToolComponent` |
| **Required Interface** | `core.contracts.IComponentLogger` (tiêm qua `initialize()`) |
| **Service Component phụ thuộc** | *Không có* (tự quản lý bảng hệ số `TO_METER` nội bộ) |

#### c. Cách thức hoạt động
1. **Kết xuất giao diện động:** Khi chọn **"Chuyển đổi độ dài"** ở cột trái, `HomeController` đọc `getInputFields()` để dựng 3 trường: `"Giá trị độ dài cần đổi"` (`key="value"`, kiểu `number`, mặc định `"1"`, gợi ý `"VD: 1"`), `"Từ đơn vị"` (`key="fromUnit"`, kiểu `select`, mặc định `"m"`) và `"Sang đơn vị"` (`key="toUnit"`, kiểu `select`, mặc định `"cm"`) với tập đơn vị `m, km, cm, inch, ft`. Đồng thời `getCalculationGuide()` hiển thị công thức 2 bước, 2 thẻ định mức (`Hệ mét (SI)`, `Hệ Anh – Mỹ`) và `"Bảng hệ số quy đổi chuẩn về đơn vị mét (m)"`.
2. **Gửi yêu cầu:** Người dùng nhập liệu và bấm **"Tính kết quả"**, gửi `POST /execute` kèm `componentId=length-converter`.
3. **Quy đổi trung gian qua mét:** `LengthConverterComponent.execute()` chuyển `value` sang `double` bằng `Double.parseDouble` (trả về `"Lỗi: Giá trị cần đổi phải là một số hợp lệ."` nếu sai) và tra `TO_METER` (`m=1.0`, `km=1000.0`, `cm=0.01`, `inch=0.0254`, `ft=0.3048`): tính `meters = value * TO_METER.get(from)` rồi `result = meters / TO_METER.get(to)`.
4. **Trả kết quả:** Định dạng tối đa 6 chữ số thập phân theo chuẩn tiếng Việt (`DecimalFormat("#,##0.######", VI)`), ghi log qua `IComponentLogger` và hiển thị trên khung kết quả của `home.html`.

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Host as HomeController
    participant Comp as LengthConverterComponent
    participant Log as HostLoggerService

    User->>Host: POST /execute (value=2.5, fromUnit=km, toUnit=ft)
    Host->>Comp: execute(inputs)
    Comp->>Comp: meters = 2.5 * 1000.0 = 2500.0 -> result = 2500.0 / 0.3048
    Comp->>Log: log("Chuyển đổi độ dài", "Thực thi thành công...")
    Comp-->>Host: "2,5 km = 8.202,099738 ft"
    Host-->>User: Hiển thị thẻ Kết quả tính toán
```

#### d. Ứng xử khi thiếu cấu phần phụ thuộc
Vì không cài đặt `IRequiresServices` và không phụ thuộc dịch vụ dùng chung nào, ngay cả khi xóa nóng cả `plugin-tax-engine.jar` và `plugin-exchange-rate.jar` khỏi `app-host/plugins/` rồi bấm **"Nạp lại tính năng"**, công cụ **Chuyển đổi độ dài** vẫn không hiện cảnh báo và tính toán bình thường 100%, chứng minh tính cô lập lỗi giữa các cấu phần.

#### e. Hình ảnh minh họa giao diện

```text
+-------------------------------------------------------------------+
| [CHÈN ẢNH CHỤP GIAO DIỆN: Chuyển đổi độ dài]                      |
| Kích thước gợi ý: ngang toàn trang                                |
| Gợi ý dữ liệu mẫu khi chụp: Giá trị độ dài cần đổi = 2.5,         |
| Từ đơn vị = km, Sang đơn vị = ft -> Kết quả:                      |
| "2,5 km = 8.202,099738 ft"                                        |
+-------------------------------------------------------------------+
```
*Hình 3.1: Giao diện và kết quả thực thi tính năng Chuyển đổi độ dài.*

---

### 3.2. Tính năng 2: Chuyển đổi tiền tệ (`plugin-currency-converter`) – *Tái sử dụng 1 cấu phần dịch vụ*

#### a. Giới thiệu & Mục đích minh họa CBP
Tính năng **Chuyển đổi tiền tệ** (`id = "currency-converter"`, tên hiển thị `"Chuyển đổi tiền tệ"`, `v2.0.0`) quy đổi hai chiều giữa `VND`, `USD`, `EUR` và `JPY`. Tính năng này minh họa cơ chế **tách rời công cụ giao diện khỏi nguồn dữ liệu dịch vụ**: `CurrencyConverterComponent` không giữ bảng tỷ giá riêng mà kết nối động tới `plugin-exchange-rate` qua giao diện `IExchangeRateService` lúc chạy.

#### b. Các cấu phần & Giao diện tham gia

| Thành phần | Chi tiết trong mã nguồn |
| :--- | :--- |
| **Module / Tệp `.jar`** | `plugins/plugin-currency-converter` → `plugin-currency-converter.jar` |
| **Lớp cài đặt** | `plugin.currencyconverter.CurrencyConverterComponent` (`v2.0.0`) |
| **Provided Interfaces** | `core.contracts.IToolComponent`, `core.contracts.IRequiresServices` |
| **Required Interfaces** | `core.contracts.IComponentLogger`, `core.contracts.IComponentRegistry` |
| **Service Component phụ thuộc** | `plugin-exchange-rate` (`ExchangeRateComponent`) qua `IExchangeRateService` |

#### c. Cách thức hoạt động
1. **Tra cứu dịch vụ lúc nạp:** Tại Pha 2 của `PluginManager`, `resolveServices(registry)` gán `rates = registry.resolve(IExchangeRateService.class)`.
2. **Sinh biểu mẫu từ danh mục dịch vụ:** `getInputFields()` lấy danh sách mã tiền từ `rates.getSupportedCurrencies()` (hoặc `FALLBACK_CURRENCIES` khi thiếu dịch vụ) để tạo 3 ô: `"Số tiền cần quy đổi"` (`key="amount"`, mặc định `"100"`, gợi ý `"VD: 100"`), `"Từ loại tiền"` (`key="fromCurrency"`, mặc định `"USD"`) và `"Sang loại tiền"` (`key="toCurrency"`, mặc định `"VND"`), kèm 3 thẻ tỷ giá nổi bật và `"Bảng tỷ giá cơ sở dùng trong tính toán"`.
3. **Ủy quyền quy đổi tỷ giá chéo:** Khi bấm **"Tính kết quả"**, `execute()` kiểm tra `amount` là `BigDecimal` không âm, đối chiếu mã tiền hợp lệ rồi gọi `rates.convert(amount, from, to, getName())`, `rates.getRate(from, to)` và `rates.getRateNote()`.
4. **Tách kết quả và chú thích:** Chuỗi trả về dạng `"150 EUR = 4.050.000 VND (1 EUR = 27.000 VND; tỷ giá minh họa...)"` được `HomeController.parseResultView()` tách vế chính lên thẻ kết quả lớn và đưa phần trong ngoặc đơn xuống dòng ghi chú bên dưới.

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Host as HomeController
    participant Tool as CurrencyConverterComponent
    participant Svc as ExchangeRateComponent

    User->>Host: POST /execute (amount=150, fromCurrency=EUR, toCurrency=VND)
    Host->>Tool: execute(inputs)
    Tool->>Svc: convert(150, "EUR", "VND", "Chuyển đổi tiền tệ") & getRate("EUR", "VND")
    Svc-->>Tool: Kết quả 4050000 & tỷ giá 27000
    Tool-->>Host: "150 EUR = 4.050.000 VND (1 EUR = 27.000 VND; ...)"
    Host-->>User: Hiển thị kết quả chính & chú thích nguồn tỷ giá
```

#### d. Ứng xử khi thiếu cấu phần phụ thuộc
Khi gỡ nóng `plugin-exchange-rate.jar` khỏi `plugins/` và bấm **"Nạp lại tính năng"**: mục **"Chuyển đổi tiền tệ"** ở cột trái hiện nhãn vàng **`Thiếu cấu phần dịch vụ phụ thuộc`**; khung chính hiện banner vàng yêu cầu bổ sung cấu phần cung cấp `IExchangeRateService`. Biểu mẫu vẫn giữ danh sách tiền nhờ `FALLBACK_CURRENCIES`, nhưng khi bấm **"Tính kết quả"**, hệ thống hiện hộp báo lỗi đỏ **"Không thể thực hiện phép tính"**: *"Lỗi: Thiếu cấu phần phụ thuộc IExchangeRateService — hãy chép plugin-exchange-rate.jar vào plugins/ rồi bấm Reload."*

#### e. Hình ảnh minh họa giao diện

```text
+-------------------------------------------------------------------+
| [CHÈN ẢNH CHỤP GIAO DIỆN: Chuyển đổi tiền tệ]                     |
| Kích thước gợi ý: ngang toàn trang                                |
| Gợi ý dữ liệu mẫu khi chụp: Số tiền cần quy đổi = 150,            |
| Từ loại tiền = EUR, Sang loại tiền = VND -> Kết quả:              |
| "150 EUR = 4.050.000 VND" (kèm dòng ghi chú tỷ giá cố định)       |
+-------------------------------------------------------------------+
```
*Hình 3.2: Giao diện và kết quả thực thi tính năng Chuyển đổi tiền tệ.*

---

### 3.3. Tính năng 3: Tính thuế TNCN (`plugin-tax-calculator`) – *Tái sử dụng 1 cấu phần dịch vụ*

#### a. Giới thiệu & Mục đích minh họa CBP
Tính năng **Tính thuế TNCN** (`id = "tax-calculator"`, tên hiển thị `"Tính thuế TNCN"`, `v2.0.0`) xác định thu nhập tính thuế và số thuế TNCN hàng tháng từ thu nhập trước thuế (đã trừ bảo hiểm) và số người phụ thuộc. Cấu phần này minh họa nguyên tắc **ủy quyền thuật toán nghiệp vụ cốt lõi cho dịch vụ dùng chung**: `TaxCalculatorComponent` chỉ đảm nhận biểu mẫu nhập và thuyết minh quy tắc, còn phép tính lũy tiến 7 bậc do `plugin-tax-engine` thực thi qua `ITaxEngine`.

#### b. Các cấu phần & Giao diện tham gia

| Thành phần | Chi tiết trong mã nguồn |
| :--- | :--- |
| **Module / Tệp `.jar`** | `plugins/plugin-tax-calculator` → `plugin-tax-calculator.jar` |
| **Lớp cài đặt** | `plugin.taxcalculator.TaxCalculatorComponent` (`v2.0.0`) |
| **Provided Interfaces** | `core.contracts.IToolComponent`, `core.contracts.IRequiresServices` |
| **Required Interfaces** | `core.contracts.IComponentLogger`, `core.contracts.IComponentRegistry` |
| **Service Component phụ thuộc** | `plugin-tax-engine` (`TaxEngineComponent`) qua `ITaxEngine` |

#### c. Cách thức hoạt động
1. **Kết nối `ITaxEngine`:** Tại Pha 2 lúc nạp, `resolveServices(registry)` lưu tham chiếu `taxEngine = registry.resolve(ITaxEngine.class)`.
2. **Dựng biểu mẫu và biểu thuế 7 bậc:** `getInputFields()` tạo 2 ô số kèm đơn vị: `"Thu nhập trước thuế (đã trừ bảo hiểm)"` (`key="monthlyIncome"`, mặc định `"30000000"`, đơn vị `"VNĐ"`) và `"Số người phụ thuộc"` (`key="dependents"`, mặc định `"0"`, đơn vị `"Người"`). `getCalculationGuide()` cung cấp 2 thẻ giảm trừ (`11.000.000đ`, `4.400.000đ / người`) và bảng `"Biểu thuế TNCN lũy tiến từng phần (7 bậc)"`.
3. **Xác thực và gọi `ITaxEngine`:** Khi nhấn **"Tính kết quả"**, `execute()` kiểm tra `income >= 0` và `dependents` là số nguyên không âm (để trống tính là `0`), rồi gọi `taxEngine.calculate(income, dependents, getName())` nhận về `TaxResult`.
4. **Kết xuất bóc tách:** Chuỗi `"Thu nhập tính thuế: <taxableIncome> VNĐ | Số thuế phải nộp: <tax> VNĐ"` được `HomeController.parseResultView()` tách theo `" | "`, đưa **"Số thuế phải nộp"** lên thẻ kết quả chính và liệt kê cả 2 dòng ở mục **"Diễn giải chi tiết từng khoản"**.

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Host as HomeController
    participant Tool as TaxCalculatorComponent
    participant Engine as TaxEngineComponent

    User->>Host: POST /execute (monthlyIncome=30000000, dependents=1)
    Host->>Tool: execute(inputs)
    Tool->>Engine: calculate(30000000, 1, "Tính thuế TNCN")
    Engine-->>Tool: TaxResult(taxableIncome=14600000, tax=1440000)
    Tool-->>Host: "Thu nhập tính thuế: 14.600.000 VNĐ | Số thuế phải nộp: 1.440.000 VNĐ"
    Host-->>User: Hiển thị Số thuế phải nộp & Bảng diễn giải 2 khoản
```

#### d. Ứng xử khi thiếu cấu phần phụ thuộc
Khi xóa `plugin-tax-engine.jar` khỏi `app-host/plugins/` và bấm **"Nạp lại tính năng"**, mục **"Tính thuế TNCN"** ở cột trái hiện nhãn vàng **`Thiếu cấu phần dịch vụ phụ thuộc`**, vùng chính hiện banner vàng yêu cầu bổ sung `ITaxEngine`. Nếu bấm **"Tính kết quả"**, khung lỗi đỏ báo: *"Lỗi: Thiếu cấu phần phụ thuộc ITaxEngine — hãy chép plugin-tax-engine.jar vào plugins/ rồi bấm Reload."*

#### e. Hình ảnh minh họa giao diện

```text
+-------------------------------------------------------------------+
| [CHÈN ẢNH CHỤP GIAO DIỆN: Tính thuế TNCN]                         |
| Kích thước gợi ý: ngang toàn trang                                |
| Gợi ý dữ liệu mẫu khi chụp: Thu nhập trước thuế (đã trừ bảo hiểm) |
| = 30000000 VNĐ, Số người phụ thuộc = 1 Người -> Kết quả:          |
| Số thuế phải nộp = "1.440.000 VNĐ" (TNTT = "14.600.000 VNĐ")      |
+-------------------------------------------------------------------+
```
*Hình 3.3: Giao diện và kết quả thực thi tính năng Tính thuế TNCN.*

---

### 3.4. Tính năng 4: Tính lương Gross → Net (`plugin-salary-calculator`) – *Tái sử dụng 1 cấu phần dịch vụ*

#### a. Giới thiệu & Mục đích minh họa CBP
Tính năng **Tính lương Gross → Net** (`id = "salary-gross-net"`, tên hiển thị `"Tính lương Gross → Net"`, `v1.0.0`) tính lương thực nhận hàng tháng sau khi trừ bảo hiểm bắt buộc `10,5%` và thuế TNCN. Tính năng này chứng minh **tái sử dụng chéo cùng một thể hiện dịch vụ giữa nhiều công cụ (Cross-Tool Runtime Reuse)**: nó chỉ cài đặt bước trừ bảo hiểm đặc thù của bài toán lương, sau đó gọi chính thể hiện `TaxEngineComponent` đang phục vụ *Tính thuế TNCN*, giúp mọi cập nhật luật thuế chỉ cần thực hiện trên duy nhất một gói `plugin-tax-engine.jar`.

#### b. Các cấu phần & Giao diện tham gia

| Thành phần | Chi tiết trong mã nguồn |
| :--- | :--- |
| **Module / Tệp `.jar`** | `plugins/plugin-salary-calculator` → `plugin-salary-calculator.jar` |
| **Lớp cài đặt** | `plugin.salarycalculator.SalaryCalculatorComponent` (`v1.0.0`) |
| **Provided Interfaces** | `core.contracts.IToolComponent`, `core.contracts.IRequiresServices` |
| **Required Interfaces** | `core.contracts.IComponentLogger`, `core.contracts.IComponentRegistry` |
| **Service Component phụ thuộc** | `plugin-tax-engine` (`TaxEngineComponent`) qua `ITaxEngine` (chia sẻ cùng thể hiện với Tính năng 3 & 5) |

#### c. Cách thức hoạt động
1. **Kết nối thể hiện `ITaxEngine` dùng chung:** Qua `resolveServices(registry)`, cấu phần nhận cùng tham chiếu `TaxEngineComponent` từ `ComponentRegistry`.
2. **Dựng giao diện và quy trình 5 bước:** `getInputFields()` tạo 2 trường `"Thu nhập (Gross)"` (`key="grossSalary"`, mặc định `"30000000"`, đơn vị `"VNĐ"`) và `"Số người phụ thuộc"` (`key="dependents"`, mặc định `"0"`, đơn vị `"Người"`), đi kèm 3 thẻ định mức (`11.000.000đ`, `4.400.000đ / người`, `10,5% Gross`) và bảng `"Các bước khấu trừ từ Lương Gross sang Lương Net"`.
3. **Trích bảo hiểm và gọi `ITaxEngine`:** Khi thực thi `POST /execute`, cấu phần tính bảo hiểm bắt buộc (BHXH 8% + BHYT 1,5% + BHTN 1% = `10,5%`, chưa áp trần): `insurance = gross.multiply(0.105).setScale(0, RoundingMode.HALF_UP)`, rồi truyền `gross.subtract(insurance)` vào `taxEngine.calculate(..., dependents, getName())`.
4. **Tổng hợp lương Net:** Tính `net = gross.subtract(insurance).subtract(tax.tax())` và trả về chuỗi 5 khoản ngăn cách bởi `" | "` (`Lương Gross`, `Bảo hiểm (10,5%)`, `Thu nhập tính thuế`, `Thuế TNCN`, `Lương Net`) để `HomeController` hiển thị **`Lương Net`** nổi bật và bảng diễn giải 5 dòng.

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Host as HomeController
    participant Tool as SalaryCalculatorComponent
    participant Engine as TaxEngineComponent

    User->>Host: POST /execute (grossSalary=30000000, dependents=1)
    Host->>Tool: execute(inputs)
    Tool->>Tool: insurance = round(30.000.000 * 0,105) = 3.150.000
    Tool->>Engine: calculate(26850000, 1, "Tính lương Gross → Net")
    Engine-->>Tool: TaxResult(taxableIncome=11450000, tax=967500)
    Tool->>Tool: net = 30.000.000 - 3.150.000 - 967.500 = 25.882.500
    Tool-->>Host: Chuỗi 5 khoản mục phân tách bằng " | "
    Host-->>User: Hiển thị Lương Net "25.882.500 VNĐ" & Bảng diễn giải 5 dòng
```

#### d. Ứng xử khi thiếu cấu phần phụ thuộc
Khi tháo nóng `plugin-tax-engine.jar` khỏi `plugins/` và bấm **"Nạp lại tính năng"**, mục **"Tính lương Gross → Net"** (cùng Tính năng 3 và 5) đồng loạt hiện huy hiệu vàng **`Thiếu cấu phần dịch vụ phụ thuộc`** ở cột trái và banner cảnh báo thiếu `ITaxEngine` ở vùng chính; nếu bấm **"Tính kết quả"**, hộp lỗi đỏ báo thiếu `ITaxEngine` trong khi các công cụ độ dài và tiền tệ vẫn chạy bình thường.

#### e. Hình ảnh minh họa giao diện

```text
+-------------------------------------------------------------------+
| [CHÈN ẢNH CHỤP GIAO DIỆN: Tính lương Gross → Net]                 |
| Kích thước gợi ý: ngang toàn trang                                |
| Gợi ý dữ liệu mẫu khi chụp: Thu nhập (Gross) = 30000000 VNĐ,      |
| Số người phụ thuộc = 1 Người -> Kết quả Lương Net:                |
| "25.882.500 VNĐ" (kèm bảng diễn giải 5 dòng: Gross, Bảo hiểm      |
| 3.150.000, TNTT 11.450.000, Thuế TNCN 967.500, Lương Net)         |
+-------------------------------------------------------------------+
```
*Hình 3.4: Giao diện và kết quả thực thi tính năng Tính lương Gross → Net.*

---

### 3.5. Tính năng 5: Tính lương ngoại tệ → VNĐ (`plugin-foreign-salary`) – *Tổ hợp đa cấu phần dịch vụ*

#### a. Giới thiệu & Mục đích minh họa CBP
Tính năng **Tính lương ngoại tệ → VNĐ** (`id = "foreign-salary"`, tên hiển thị `"Lương ngoại tệ → VNĐ"`, `v1.0.0`) tính lương thực nhận cho hợp đồng trả lương Gross bằng ngoại tệ (`USD`, `EUR`, `JPY`). Đây là minh chứng tiêu biểu nhất cho **Tổ hợp đa cấu phần (Multi-Service Composition)**: không tự cài đặt tỷ giá hay biểu thuế, `ForeignSalaryComponent` đóng vai trò bộ điều phối ghép nối đồng thời hai dịch vụ `IExchangeRateService` và `ITaxEngine` thành một quy trình hoàn chỉnh.

#### b. Các cấu phần & Giao diện tham gia

| Thành phần | Chi tiết trong mã nguồn |
| :--- | :--- |
| **Module / Tệp `.jar`** | `plugins/plugin-foreign-salary` → `plugin-foreign-salary.jar` |
| **Lớp cài đặt** | `plugin.foreignsalary.ForeignSalaryComponent` (`v1.0.0`) |
| **Provided Interfaces** | `core.contracts.IToolComponent`, `core.contracts.IRequiresServices` |
| **Required Interfaces** | `core.contracts.IComponentLogger`, `core.contracts.IComponentRegistry` |
| **Service Component phụ thuộc** | Tổ hợp **2 dịch vụ**: `plugin-exchange-rate` (`IExchangeRateService`) **và** `plugin-tax-engine` (`ITaxEngine`) |

#### c. Cách thức hoạt động
1. **Phân giải kép 2 dịch vụ:** `getRequiredServices()` khai báo `List.of(IExchangeRateService.class, ITaxEngine.class)`; `resolveServices(registry)` lấy đồng thời cả `rates` và `taxEngine` từ `ComponentRegistry`.
2. **Dựng biểu mẫu lọc ngoại tệ:** `getInputFields()` lấy danh sách tiền từ `rates.getSupportedCurrencies()` và lọc bỏ `"VND"` để giữ `["USD", "EUR", "JPY"]` (hoặc dùng `FALLBACK_CURRENCIES` khi thiếu dịch vụ), tạo 3 trường: `"Lương Gross ngoại tệ / tháng"` (`key="amount"`, mặc định `"2000"`, đơn vị `"Ngoại tệ"`), `"Loại tiền tệ"` (`key="currency"`, mặc định `"USD"`) và `"Số người phụ thuộc"` (`key="dependents"`, mặc định `"0"`, đơn vị `"Người"`), kèm `"Bảng tỷ giá tham chiếu quy đổi lương ngoại tệ"`.
3. **Điều phối nối tiếp 2 dịch vụ:** Khi nhấn **"Tính kết quả"**, `execute()` thực hiện 4 bước: (i) gọi `rates.convert(amount, currency, "VND", getName())` làm tròn ra `grossVnd`; (ii) trừ bảo hiểm `10,5%` trên `grossVnd`; (iii) gọi `taxEngine.calculate(grossVnd.subtract(insurance), dependents, getName())` lấy thuế TNCN; (iv) tính `netVnd` rồi gọi lại `rates.convert(netVnd, "VND", currency, getName())` để quy đổi ngược sang ngoại tệ đối chiếu.
4. **Hiển thị kết quả:** Chuỗi 4 khoản mục (`Gross`, `Bảo hiểm (10,5%)`, `Thuế TNCN`, `Net` kèm xấp xỉ ngoại tệ) và ghi chú tỷ giá được `HomeController` tách thành thẻ kết quả chính và bảng diễn giải chi tiết.

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Host as HomeController
    participant Tool as ForeignSalaryComponent
    participant Rate as ExchangeRateComponent
    participant Tax as TaxEngineComponent

    User->>Host: POST /execute (amount=2000, currency=USD, dependents=1)
    Host->>Tool: execute(inputs)
    Tool->>Rate: 1) convert(2000, "USD", "VND") -> grossVnd = 50.000.000
    Tool->>Tool: 2) insurance = 10,5% * 50.000.000 = 5.250.000
    Tool->>Tax: 3) calculate(44750000, 1) -> tax = 4.220.000
    Tool->>Rate: 4) convert(netVnd=40530000, "VND", "USD") -> 1.621,2 USD
    Tool-->>Host: Chuỗi 4 khoản mục + ghi chú tỷ giá cố định
    Host-->>User: Hiển thị Net "40.530.000 VNĐ ≈ 1.621,2 USD" & Bảng diễn giải
```

#### d. Ứng xử khi thiếu cấu phần phụ thuộc
Nhờ kiểm tra độc lập cả `rates` và `taxEngine`, tính năng phản ứng chính xác với từng trường hợp tháo nóng trong `plugins/`:
- Nếu thiếu một trong hai tệp (`plugin-exchange-rate.jar` hoặc `plugin-tax-engine.jar`), cột trái hiện nhãn vàng **`Thiếu cấu phần dịch vụ phụ thuộc`**, banner vàng ở trang chính chỉ đúng tên giao diện còn thiếu, và khi bấm **"Tính kết quả"** hộp lỗi đỏ nêu đích danh gói `.jar` cần chép.
- Nếu tháo cả hai tệp dịch vụ cùng lúc, banner vàng liệt kê đủ 2 dòng cho `IExchangeRateService` và `ITaxEngine`, đồng thời `execute()` báo lỗi gộp: *"Lỗi: Thiếu cấu phần phụ thuộc IExchangeRateService (plugin-exchange-rate.jar), ITaxEngine (plugin-tax-engine.jar) — hãy chép vào plugins/ rồi bấm Reload."* Khi chép đủ hai tệp và nhấn **"Nạp lại tính năng"**, liên kết kép tự động khôi phục.

#### e. Hình ảnh minh họa giao diện

```text
+-------------------------------------------------------------------+
| [CHÈN ẢNH CHỤP GIAO DIỆN: Lương ngoại tệ → VNĐ]                   |
| Kích thước gợi ý: ngang toàn trang                                |
| Gợi ý dữ liệu mẫu khi chụp: Lương Gross ngoại tệ / tháng = 2000,  |
| Loại tiền tệ = USD, Số người phụ thuộc = 1 Người -> Kết quả Net:  |
| "40.530.000 VNĐ ≈ 1.621,2 USD" (Gross: 50.000.000 VNĐ |           |
| Bảo hiểm: 5.250.000 | Thuế TNCN: 4.220.000)                       |
+-------------------------------------------------------------------+
```
*Hình 3.5: Giao diện và kết quả thực thi tính năng Lương ngoại tệ → VNĐ.*

---

## KẾT LUẬN

Dự án **`JavaCBP` – "Công cụ Tính toán & Chuyển đổi"** đã hiện thực hóa hoàn chỉnh kiến trúc **Lập trình Hướng Cấu Phần** trên nền tảng Java 17 và Spring Boot 3.4.1. Việc tách bạch hợp đồng `core-contracts` (`<scope>provided</scope>`), khung chứa `app-host` nạp bytecode trực tiếp từ RAM qua `PluginClassLoader` và hệ sinh thái 7 cấu phần `.jar` độc lập đã đảm bảo trọn vẹn tính hộp đen, cắm nóng không khóa tệp, cô lập định danh kiểu và tái sử dụng đa tầng các cấu phần dịch vụ lúc chạy mà không cần dừng hay biên dịch lại ứng dụng chủ.
