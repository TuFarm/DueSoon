# Chạy server DueSoon trên máy host, để Cloudflare Tunnel trỏ vào. Owner: Tú.
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\run_server.ps1            # chạy thử, Ctrl+C để dừng
#   powershell -ExecutionPolicy Bypass -File server\scripts\run_server.ps1 -KeepAlive # tự chạy lại nếu server tắt
#
# - Chỉ nghe ở 127.0.0.1: người ngoài chỉ vào được qua tunnel (HTTPS), không vào thẳng máy.
# - Cấu hình (DATABASE_URL, JWT_SECRET) đọc từ server\.env.
# - Log ghi vào server\logs\server.log (khi chạy với -KeepAlive).
# Hướng dẫn đầy đủ: docs/DEPLOY.md
param(
    [int]$Port = 0,   # 0 = cổng mặc định trong common.ps1 (8765)
    [switch]$KeepAlive
)

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"
if (-not $Port) { $Port = $DueSoonDefaultPort }
$serverDir = Split-Path -Parent $PSScriptRoot
Set-Location $serverDir

if (-not (Test-Path ".venv\Scripts\python.exe")) {
    throw "Chưa có server\.venv. Chạy: python -m venv .venv ; .venv\Scripts\pip install -r requirements.txt"
}
if (-not (Test-Path ".env")) {
    throw "Chưa có server\.env. Copy từ server\.env.example rồi điền DATABASE_URL và JWT_SECRET."
}

$env:PYTHONUNBUFFERED = "1"  # log ghi ra ngay, không bị giữ trong bộ đệm
$env:PYTHONUTF8 = "1"        # log tiếng Việt không lỗi font
$uvicorn = ".venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port $Port"

if (-not $KeepAlive) {
    Invoke-Expression $uvicorn
    return
}

New-Item -ItemType Directory -Force "logs" | Out-Null
$log = "logs\server.log"
while ($true) {
    if ((Test-Path $log) -and (Get-Item $log).Length -gt 10MB) {
        Move-Item $log "$log.old" -Force  # giữ log gọn, chỉ lưu một bản cũ
    }
    Add-Content $log "===== $(Get-Date -Format s) start server on 127.0.0.1:$Port ====="
    # Chạy qua cmd để gom cả stdout lẫn stderr vào file (PowerShell 5.1 xử lý stderr của exe không tốt).
    cmd.exe /d /c "$uvicorn >> $log 2>&1"
    Add-Content $log "===== $(Get-Date -Format s) server stopped (exit $LASTEXITCODE), restart in 5s ====="
    Start-Sleep -Seconds 5
}
