<#
.SYNOPSIS
    Build các project Plugin và chép file .dll sang src/App.Host/plugins/.

.EXAMPLE
    ./scripts/copy-plugins.ps1                          # build + chép tất cả plugin (2 dịch vụ + 5 tính năng)
    ./scripts/copy-plugins.ps1 -Plugins LengthConverter # chỉ chép 1 plugin (demo cắm nóng từng bước)
    ./scripts/copy-plugins.ps1 -Clean                   # xóa toàn bộ .dll trong plugins/
#>
param(
    [string[]] $Plugins = @("TaxEngine", "ExchangeRate", "LengthConverter", "CurrencyConverter", "TaxCalculator", "SalaryCalculator", "ForeignSalary"),
    [string]   $Configuration = "Debug",
    [switch]   $NoBuild,
    [switch]   $Clean
)

$ErrorActionPreference = "Stop"
$root      = Split-Path -Parent $PSScriptRoot
$pluginDir = Join-Path $root "src/App.Host/plugins"
New-Item -ItemType Directory -Force -Path $pluginDir | Out-Null

if ($Clean) {
    Get-ChildItem -Path $pluginDir -Filter *.dll | Remove-Item -Force
    Write-Host "Đã xóa toàn bộ .dll trong $pluginDir" -ForegroundColor Yellow
    return
}

foreach ($name in $Plugins) {
    $projName = "Plugin.$name"
    $projDir  = Join-Path $root "src/Plugins/$projName"
    $csproj   = Join-Path $projDir "$projName.csproj"

    if (-not (Test-Path $csproj)) {
        Write-Warning "Không tìm thấy $csproj - bỏ qua."
        continue
    }

    if (-not $NoBuild) {
        Write-Host "Build $projName ..." -ForegroundColor Cyan
        dotnet build $csproj -c $Configuration --nologo -v q
        if ($LASTEXITCODE -ne 0) { throw "Build $projName thất bại." }
    }

    $dll = Join-Path $projDir "bin/$Configuration/net9.0/$projName.dll"
    if (-not (Test-Path $dll)) { throw "Không tìm thấy $dll" }

    Copy-Item $dll -Destination $pluginDir -Force
    Write-Host "  -> Đã chép $projName.dll vào plugins/" -ForegroundColor Green
}

Write-Host "Hoàn tất. Bấm 'Reload Plugins' trên trình duyệt để nạp cấu phần mới." -ForegroundColor Green
