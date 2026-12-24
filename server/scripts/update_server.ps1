# Cập nhật server trên máy host khi có code mới trên main. Owner: Tú.
# Mở PowerShell bằng "Run as Administrator", đứng ở thư mục DueSoon:
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\update_server.ps1
#
# Lấy code mới (git pull), cài thư viện mới nếu có, rồi khởi động lại server.
# Không đụng tới server\.env và dữ liệu trong MySQL.
#Requires -RunAsAdministrator
param([int]$Port = 0)   # 0 = lấy cổng từ task "DueSoon API"

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"
if (-not $Port) {
    $task = Get-ScheduledTask -TaskName "DueSoon API" -ErrorAction SilentlyContinue
    if ($task -and $task.Actions[0].Arguments -match "-Port (\d+)") { $Port = [int]$Matches[1] }
    else { $Port = $DueSoonDefaultPort }
}
$serverDir = Split-Path -Parent $PSScriptRoot
Set-Location (Split-Path -Parent $serverDir)

git pull --ff-only
if ($LASTEXITCODE -ne 0) { throw "git pull lỗi (có file sửa tay trên máy host?). Xem 'git status'." }

$venvPy = Join-Path $serverDir ".venv\Scripts\python.exe"
if (-not (Test-Path $venvPy)) { throw "Chưa có server\.venv. Chạy setup_host.ps1 trước." }
& $venvPy -m pip install --disable-pip-version-check -q -r (Join-Path $serverDir "requirements.txt")
if ($LASTEXITCODE -ne 0) { throw "pip install lỗi, xem thông báo phía trên." }

# Chỉ tắt uvicorn của DueSoon (không tắt vòng lặp): run_server.ps1 -KeepAlive bật lại bản mới sau 5 giây.
$procs = @(Get-DueSoonServerProcess $Port)
if ($procs.Count -eq 0) {
    Write-Host "Không thấy server DueSoon ở cổng $Port. Bật bằng: Start-ScheduledTask -TaskName 'DueSoon API'"
    return
}
$procs | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Write-Host "Đã tắt server cũ ở cổng $Port, chờ task bật lại..."

Start-Sleep -Seconds 5
if (-not (Wait-DueSoonHealth $Port)) { throw "Server chưa trả lời sau khi cập nhật. Xem server\logs\server.log" }
Write-Host "Server đã chạy bản mới ở http://127.0.0.1:$Port" -ForegroundColor Green
