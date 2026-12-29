<#
.SYNOPSIS
    Build các module Plugin bằng Maven và chép file .jar sang app-host/plugins/.

.EXAMPLE
    .\scripts\copy-plugins.ps1                            # build + chép tất cả (2 dịch vụ + 5 tính năng)
    .\scripts\copy-plugins.ps1 -Plugins length-converter  # chỉ chép 1 plugin (demo cắm nóng từng bước)
    .\scripts\copy-plugins.ps1 -NoBuild                   # chỉ chép file .jar đã build sẵn
    .\scripts\copy-plugins.ps1 -Clean                     # xóa toàn bộ .jar trong app-host/plugins/
#>
param(
    [string[]] $Plugins = @(
        "tax-engine",
        "exchange-rate",
        "length-converter",
        "currency-converter",
        "tax-calculator",
        "salary-calculator",
        "foreign-salary"
    ),
    [switch] $NoBuild,
    [switch] $Clean
)

$ErrorActionPreference = "Stop"
$root      = Split-Path -Parent $PSScriptRoot
$pluginDir = Join-Path $root "app-host/plugins"
New-Item -ItemType Directory -Force -Path $pluginDir | Out-Null

if ($Clean) {
    Get-ChildItem -Path $pluginDir -Filter *.jar | Remove-Item -Force
    Write-Host "Đã xóa toàn bộ .jar trong $pluginDir" -ForegroundColor Yellow
    return
}

if (-not $NoBuild) {
    $moduleList = ($Plugins | ForEach-Object { "plugins/plugin-$_" }) -join ","
    Write-Host "Build core-contracts + các plugin ($moduleList) ..." -ForegroundColor Cyan
    Push-Location $root
    try {
        mvn -q -DskipTests install -pl "core-contracts,$moduleList"
        if ($LASTEXITCODE -ne 0) { throw "Maven build thất bại." }
    } finally {
        Pop-Location
    }
}

foreach ($name in $Plugins) {
    $artifact = "plugin-$name"
    $jar = Join-Path $root "plugins/$artifact/target/$artifact.jar"
    if (-not (Test-Path $jar)) {
        throw "Không tìm thấy $jar (hãy chạy mvn package trước hoặc bỏ cờ -NoBuild)."
    }
    Copy-Item $jar -Destination $pluginDir -Force
    Write-Host "  -> Đã chép $artifact.jar vào app-host/plugins/" -ForegroundColor Green
}

Write-Host "Hoàn tất. Bấm 'Reload Plugins' trên trình duyệt để nạp cấu phần mới." -ForegroundColor Green
