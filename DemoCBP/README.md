# DemoCBP – Máy tính & Chuyển đổi đơn vị (Lập trình Hướng Cấu Phần)

Ứng dụng ASP.NET Core MVC (.NET 9) minh họa **Component-Based Programming** với kiến trúc **Plugin động**:

| Thành phần | Vai trò |
|---|---|
| `src/Core.Contracts` | Hợp đồng: `IToolComponent` (*Provided*), `IComponentLogger` (*Required*), DTO `InputField` |
| `src/App.Host` | Container + Web UI. **Chỉ** tham chiếu `Core.Contracts`; nạp plugin từ `plugins/` lúc runtime |
| `src/Plugins/Plugin.*` | 3 cấu phần độc lập: chuyển đổi độ dài, tiền tệ, tính thuế TNCN |

Điểm kỹ thuật chính:
- Nạp plugin bằng `AssemblyLoadContext(isCollectible: true)` + `File.ReadAllBytes → MemoryStream → LoadFromStream` ⇒ **không khóa file `.dll`**, có thể chép thêm / ghi đè / xóa khi server đang chạy.
- Plugin tham chiếu `Core.Contracts` với `<Private>false</Private>` + `<ExcludeAssets>runtime</ExcludeAssets>`, và `PluginLoadContext.Load()` trả về `null` cho `Core.Contracts` ⇒ dùng chung kiểu từ Default context (không xung đột Type Identity).
- Host tiêm `IComponentLogger` vào plugin qua `Initialize(logger)`; mọi lần plugin thực thi đều ghi log và hiển thị ở bảng **Nhật ký hệ thống**.

## Yêu cầu
- .NET SDK 9.0

## Cách chạy

```bash
dotnet build DemoCBP.sln
dotnet run --project src/App.Host
```

Mở trình duyệt tại `http://localhost:5080`. Lần đầu thư mục `src/App.Host/plugins/` trống nên trang sẽ hiển thị **0 cấu phần**.

## Kịch bản demo cắm nóng (không tắt server)

> Các file DLL nằm ở `src/Plugins/<Tên>/bin/Debug/net9.0/Plugin.<Tên>.dll`.
> Có thể dùng script: `./scripts/copy-plugins.ps1 -Plugins <Tên>` (PowerShell) để build + chép.

**Bước 1 – Cắm cấu phần Chuyển đổi độ dài**
```powershell
copy src\Plugins\Plugin.LengthConverter\bin\Debug\net9.0\Plugin.LengthConverter.dll src\App.Host\plugins\
```
Bấm **Nạp lại cấu phần (Reload Plugins)** → xuất hiện 1 cấu phần. Chọn nó, nhập `2.5 km → ft`, bấm **Thực thi**.

**Bước 2 – Cắm thêm Chuyển đổi tiền tệ**
```powershell
copy src\Plugins\Plugin.CurrencyConverter\bin\Debug\net9.0\Plugin.CurrencyConverter.dll src\App.Host\plugins\
```
Bấm **Reload Plugins** → 2 cấu phần. Thử `100 USD → VND`.

**Bước 3 – Cắm thêm Tính thuế TNCN**
```powershell
copy src\Plugins\Plugin.TaxCalculator\bin\Debug\net9.0\Plugin.TaxCalculator.dll src\App.Host\plugins\
```
Bấm **Reload Plugins** → 3 cấu phần. Thử thu nhập `30000000`, `1` người phụ thuộc → thuế `1.440.000 VNĐ`.

**Gỡ nóng (tuỳ chọn):** xóa một file `.dll` khỏi `plugins/` (file không bị khóa) rồi bấm Reload – cấu phần biến mất ngay. Một file `.dll` hỏng cũng chỉ ghi log lỗi, không làm sập ứng dụng.

Lệnh tương đương trên Linux/macOS: `cp src/Plugins/Plugin.X/bin/Debug/net9.0/Plugin.X.dll src/App.Host/plugins/`.
