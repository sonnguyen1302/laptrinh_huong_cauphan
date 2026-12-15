using App.Host.Services;
using Core.Contracts;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllersWithViews();

// Xuất tiếng Việt có dấu trực tiếp trong HTML (không mã hóa thành &#x...;)
builder.Services.Configure<Microsoft.Extensions.WebEncoders.WebEncoderOptions>(o =>
    o.TextEncoderSettings = new System.Text.Encodings.Web.TextEncoderSettings(System.Text.Unicode.UnicodeRanges.All));

// Container services (Singleton)
builder.Services.AddSingleton<HostLoggerService>();
builder.Services.AddSingleton<IComponentLogger>(sp => sp.GetRequiredService<HostLoggerService>());
builder.Services.AddSingleton<PluginManager>();

var app = builder.Build();

// Nạp cấu phần ngay khi ứng dụng khởi động
app.Services.GetRequiredService<PluginManager>().LoadPlugins();

if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Home/Error");
}

app.UseStaticFiles();
app.UseRouting();

app.MapControllerRoute(
    name: "default",
    pattern: "{controller=Home}/{action=Index}/{id?}");

app.Run();
