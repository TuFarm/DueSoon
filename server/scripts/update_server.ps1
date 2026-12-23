# Cập nhật server trên máy host khi có code mới trên main. Owner: Tú.
# Mở PowerShell bằng "Run as Administrator", đứng ở thư mục DueSoon:
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\update_server.ps1
#
# Lấy code mới (git pull), cài thư viện mới nếu có, rồi khởi động lại server.
# Không đụng tới server\.env và dữ liệu trong MySQL.
#Requires -RunAsAdministrator
param([int]$Port = 8000)

$ErrorActionPreference = "Stop"
$serverDir = Split-Path -Parent $PSScriptRoot
Set-Location (Split-Path -Parent $serverDir)

git pull --ff-only
if ($LASTEXITCODE -ne 0) { throw "git pull lỗi (có file sửa tay trên máy host?). Xem 'git status'." }

$venvPy = Join-Path $serverDir ".venv\Scripts\python.exe"
if (-not (Test-Path $venvPy)) { throw "Chưa có server\.venv. Chạy setup_host.ps1 trước." }
& $venvPy -m pip install --disable-pip-version-check -q -r (Join-Path $serverDir "requirements.txt")
if ($LASTEXITCODE -ne 0) { throw "pip install lỗi, xem thông báo phía trên." }

# Tắt python đang giữ cổng; vòng lặp trong task (run_server.ps1 -KeepAlive) bật lại bản mới sau 5 giây.
$listeners = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
if (-not $listeners) {
    Write-Host "Không có server nào đang chạy ở cổng $Port. Bật bằng: Start-ScheduledTask -TaskName 'DueSoon API'"
    return
}
$listeners | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
Write-Host "Đã tắt server cũ, chờ task bật lại..."

Start-Sleep -Seconds 5
for ($i = 0; $i -lt 30; $i++) {
    try {
        $res = Invoke-RestMethod "http://127.0.0.1:$Port/health" -TimeoutSec 2
        if ($res.status -eq "ok") {
            Write-Host "Server đã chạy bản mới." -ForegroundColor Green
            return
        }
    } catch { Start-Sleep -Seconds 1 }
}
throw "Server chưa trả lời sau khi cập nhật. Xem server\logs\server.log"
