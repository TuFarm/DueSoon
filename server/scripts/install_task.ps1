# Cho server DueSoon tự chạy khi máy host khởi động (Windows Task Scheduler). Owner: Tú.
# Chạy trong PowerShell "Run as Administrator":
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\install_task.ps1              # cài + chạy ngay
#   powershell -ExecutionPolicy Bypass -File server\scripts\install_task.ps1 -Uninstall   # gỡ
#
# Task chạy bằng tài khoản SYSTEM (không cần đăng nhập Windows), giống service cloudflared.
#Requires -RunAsAdministrator
param(
    [int]$Port = 0,   # 0 = cổng mặc định trong common.ps1 (8765)
    [switch]$Uninstall
)

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"
if (-not $Port) { $Port = $DueSoonDefaultPort }
$taskName = "DueSoon API"

if ($Uninstall) {
    Stop-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
    Unregister-ScheduledTask -TaskName $taskName -Confirm:$false -ErrorAction SilentlyContinue
    # Dừng task chưa chắc tắt tiến trình con -> tắt uvicorn của DueSoon (chỉ của DueSoon, server khác giữ nguyên).
    $n = Stop-DueSoonServer 0
    Write-Host "Đã gỡ task '$taskName' và tắt $n tiến trình server DueSoon."
    return
}

# Cài lại hoặc đổi cổng: dừng task cũ, tắt server DueSoon cũ (mọi cổng, chỉ của DueSoon), rồi mới kiểm tra cổng mới.
Stop-ScheduledTask -TaskName $taskName -ErrorAction SilentlyContinue
[void](Stop-DueSoonServer 0)
Start-Sleep -Seconds 1
Assert-PortFreeForDueSoon $Port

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
