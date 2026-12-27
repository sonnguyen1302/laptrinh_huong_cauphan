# DemoCBP – Máy tính & Chuyển đổi đơn vị (Lập trình Hướng Cấu Phần)

Ứng dụng ASP.NET Core MVC (.NET 9) minh họa **Component-Based Programming** với kiến trúc **Plugin động** và **tái sử dụng cấu phần**.

| Thành phần | Loại | Vai trò |
|---|---|---|
| `src/Core.Contracts` | Hợp đồng | `IToolComponent` (*Provided*), `IComponentLogger`, `IComponentRegistry` (*Required*), `IServiceComponent`, `IRequiresServices`, `ITaxEngine`, `IExchangeRateService`, DTO |
| `src/App.Host` | Container + Web UI | **Chỉ** tham chiếu `Core.Contracts`; nạp plugin từ `plugins/` lúc runtime |
| `Plugin.TaxEngine` | **Cấu phần dịch vụ dùng chung** | Cung cấp `ITaxEngine` (biểu thuế TNCN 7 bậc) |
| `Plugin.ExchangeRate` | **Cấu phần dịch vụ dùng chung** | Cung cấp `IExchangeRateService` (bảng tỷ giá minh họa) |
| `Plugin.LengthConverter` | Tính năng | Chuyển đổi độ dài (độc lập) |
| `Plugin.CurrencyConverter` | Tính năng | Chuyển đổi tiền tệ — dùng lại **ExchangeRate** |
| `Plugin.TaxCalculator` | Tính năng | Tính thuế TNCN — dùng lại **TaxEngine** |
| `Plugin.SalaryCalculator` | Tính năng | Tính lương Gross → Net — dùng lại **TaxEngine** |
| `Plugin.ForeignSalary` | Tính năng | Lương ngoại tệ → VNĐ — dùng lại **ExchangeRate + TaxEngine** |

## Tái sử dụng cấu phần

```mermaid
flowchart LR
    TC["Tính thuế TNCN"] -->|ITaxEngine| TE["TaxEngine (dùng chung)"]
    SC["Lương Gross → Net"] -->|ITaxEngine| TE
    FS["Lương ngoại tệ → VNĐ"] -->|ITaxEngine| TE
    FS -->|IExchangeRateService| ER["ExchangeRate (dùng chung)"]
    CC["Chuyển đổi tiền tệ"] -->|IExchangeRateService| ER
```

- **TaxEngine** được **3 tính năng** dùng chung; **ExchangeRate** được **2 tính năng** dùng chung.
- Host nạp theo 2 pha: (1) cấu phần dịch vụ → đăng ký vào `IComponentRegistry`; (2) tính năng → `Initialize(logger)` rồi `ResolveServices(registry)`.
- Mọi tính năng nhận **cùng một thể hiện** dịch vụ: nhật ký ghi `[#mã-thể-hiện] Phục vụ '<tính năng>' (lần gọi thứ N)` — mã giống nhau, số lần gọi tăng dần qua các tính năng khác nhau.
- Giao diện hiển thị mục **"Cấu phần dịch vụ dùng chung"** kèm *"Được dùng bởi N tính năng"*, và trạng thái phụ thuộc ✔/✘ trên từng tính năng.

## Kỹ thuật nạp nóng
- `AssemblyLoadContext(isCollectible: true)` + `File.ReadAllBytes → MemoryStream → LoadFromStream` ⇒ **không khóa file `.dll`**.
- Plugin tham chiếu `Core.Contracts` với `<Private>false</Private>` + `<ExcludeAssets>runtime</ExcludeAssets>`; `PluginLoadContext.Load()` trả về `null` ⇒ dùng chung kiểu từ Default context.

## Cách chạy

Yêu cầu: **.NET SDK 9.0**.

```bash
dotnet build DemoCBP.sln
dotnet run --project src/App.Host
```

Mở `http://localhost:5080`. Lần đầu thư mục `src/App.Host/plugins/` trống ⇒ **0 tính năng**.

> DLL nằm ở `src/Plugins/<Tên>/bin/Debug/net9.0/Plugin.<Tên>.dll`.
> Có thể dùng `./scripts/copy-plugins.ps1 -Plugins <Tên>` để build + chép (bỏ `-Plugins` để chép tất cả).

## Kịch bản demo 1 – Cắm nóng 3 bước (không tắt server)

**Bước 1** – Chuyển đổi độ dài (không phụ thuộc gì):
```powershell
copy src\Plugins\Plugin.LengthConverter\bin\Debug\net9.0\Plugin.LengthConverter.dll src\App.Host\plugins\
```
Bấm **Reload Plugins** → 1 tính năng. Thử `2.5 km → ft`.

**Bước 2** – Chuyển đổi tiền tệ + dịch vụ tỷ giá:
```powershell
copy src\Plugins\Plugin.ExchangeRate\bin\Debug\net9.0\Plugin.ExchangeRate.dll src\App.Host\plugins\
copy src\Plugins\Plugin.CurrencyConverter\bin\Debug\net9.0\Plugin.CurrencyConverter.dll src\App.Host\plugins\
```
Reload → 2 tính năng, 1 dịch vụ dùng chung. Thử `100 USD → VND`.

**Bước 3** – Tính thuế TNCN + dịch vụ tính thuế:
```powershell
copy src\Plugins\Plugin.TaxEngine\bin\Debug\net9.0\Plugin.TaxEngine.dll src\App.Host\plugins\
copy src\Plugins\Plugin.TaxCalculator\bin\Debug\net9.0\Plugin.TaxCalculator.dll src\App.Host\plugins\
```
Reload → 3 tính năng, 2 dịch vụ. Thử thu nhập `30000000`, `1` người phụ thuộc → thuế `1.440.000 VNĐ`.

## Kịch bản demo 2 – Chứng minh tái sử dụng cấu phần

1. Chép thêm `Plugin.SalaryCalculator.dll` và `Plugin.ForeignSalary.dll` (hoặc chạy `./scripts/copy-plugins.ps1`) → Reload.
   Mục *Cấu phần dịch vụ dùng chung* hiển thị: **TaxEngine – Được dùng bởi 3 tính năng**, **ExchangeRate – Được dùng bởi 2 tính năng**.
2. Lần lượt thực thi *Tính thuế TNCN* rồi *Tính lương Gross → Net*: trong nhật ký, dòng của **TaxEngine** có **cùng mã thể hiện** `#xxxxxx` và số lần gọi tăng 1 → 2.
3. **Gỡ cấu phần dùng chung**: xóa `Plugin.TaxEngine.dll` khỏi `plugins/` → Reload.
   Cả *Tính thuế TNCN*, *Lương Gross → Net* và *Lương ngoại tệ* đều hiện **✘ ITaxEngine** và báo *thiếu cấu phần phụ thuộc* khi thực thi.
4. Chép lại `Plugin.TaxEngine.dll` → Reload → cả 3 tính năng hoạt động trở lại.

Lệnh tương đương trên Linux/macOS: `cp src/Plugins/Plugin.X/bin/Debug/net9.0/Plugin.X.dll src/App.Host/plugins/`.
