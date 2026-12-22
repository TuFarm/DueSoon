# Cho server DueSoon tự chạy khi máy host khởi động (Windows Task Scheduler). Owner: Tú.
# Chạy trong PowerShell "Run as Administrator":
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\install_task.ps1              # cài + chạy ngay
#   powershell -ExecutionPolicy Bypass -File server\scripts\install_task.ps1 -Uninstall   # gỡ
#
# Task chạy bằng tài khoản SYSTEM (không cần đăng nhập Windows), giống service cloudflared.
#Requires -RunAsAdministrator
param(
    [int]$Port = 8000,
    [switch]$Uninstall
)

$ErrorActionPreference = "Stop"
$taskName = "DueSoon API"

if ($Uninstall) {
    Stop-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
    Unregister-ScheduledTask -TaskName $taskName -Confirm:$false
    # Dừng task chưa chắc tắt tiến trình con -> tắt python đang giữ cổng.
    Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
    Write-Host "Đã gỡ task '$taskName' và tắt server ở cổng $Port."
    return
}

$script = Join-Path $PSScriptRoot "run_server.ps1"
$action = New-ScheduledTaskAction -Execute "powershell.exe" `
    -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$script`" -Port $Port -KeepAlive"
$trigger = New-ScheduledTaskTrigger -AtStartup
$principal = New-ScheduledTaskPrincipal -UserId "SYSTEM" -LogonType ServiceAccount -RunLevel Highest
$settings = New-ScheduledTaskSettingsSet -ExecutionTimeLimit ([TimeSpan]::Zero) `
    -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -StartWhenAvailable

Register-ScheduledTask -TaskName $taskName -Action $action -Trigger $trigger `
    -Principal $principal -Settings $settings -Force | Out-Null
Start-ScheduledTask -TaskName $taskName

Write-Host "Đã cài task '$taskName' (chạy khi khởi động máy) và bật server ở http://127.0.0.1:$Port"
Write-Host "Kiểm tra: curl http://127.0.0.1:$Port/health   Log: server\logs\server.log"
