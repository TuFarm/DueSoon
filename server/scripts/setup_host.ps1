# Cài server DueSoon lên máy host mới, chạy MỘT lần sau khi clone repo. Owner: Tú.
# Mở PowerShell bằng "Run as Administrator", đứng ở thư mục DueSoon:
#
#   powershell -ExecutionPolicy Bypass -File server\scripts\setup_host.ps1
#
# Script làm lần lượt (chạy lại nhiều lần cũng được, bước nào xong rồi thì bỏ qua):
#   1. Kiểm tra Python 3.11+ và MySQL đã cài chưa.
#   2. Tạo server\.venv và cài thư viện.
#   3. Tạo DB `duesoon` + user `duesoon` với mật khẩu ngẫu nhiên, ghi server\.env (JWT_SECRET ngẫu nhiên).
#      Đã có server\.env thì giữ nguyên, không đụng vào DB.
#   4. Nạp dữ liệu demo (seed.py).
#   5. Cài task tự chạy server khi bật máy (install_task.ps1) và tắt chế độ ngủ khi cắm điện.
#   6. Gọi thử /health, rồi chỉ cách gắn hostname vào tunnel.
# Hướng dẫn đầy đủ: docs/DEPLOY.md
#Requires -RunAsAdministrator
param(
    [int]$Port = 0,   # 0 = cổng mặc định trong common.ps1 (8765)
    [switch]$NoTask,   # không cài task tự chạy (chỉ cài đặt, tự chạy run_server.ps1 sau)
    [switch]$AllowSleep # không đổi cài đặt ngủ của máy
)

$ErrorActionPreference = "Stop"
. "$PSScriptRoot\common.ps1"
if (-not $Port) { $Port = $DueSoonDefaultPort }
$serverDir = Split-Path -Parent $PSScriptRoot
Set-Location $serverDir

function Write-Step($text) { Write-Host "`n==> $text" -ForegroundColor Cyan }

function New-RandomString([int]$Length) {
    # Chỉ chữ và số: không phải mã hoá URL khi đặt vào DATABASE_URL.
    $chars = [char[]]"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    $bytes = New-Object byte[] $Length
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
}

# ---------- 1. Python + MySQL ----------
Write-Step "Kiểm tra Python và MySQL"
$python = $null
$candidates = @(
    @{ Name = "py"; Args = @("-3") },   # py launcher, có sẵn khi cài Python bản Windows
    @{ Name = "python"; Args = @() }
)
foreach ($candidate in $candidates) {
    $exe = Get-Command $candidate.Name -CommandType Application -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if (-not $exe) { continue }
    $pyArgs = $candidate.Args
    $ver = $null
    try {
        # "python" có thể chỉ là lối tắt mở Microsoft Store -> không in gì, coi như chưa cài.
        $ver = & $exe.Source @pyArgs -c "import sys; print('%d.%d' % sys.version_info[:2])"
    } catch { $ver = $null }
    if ($LASTEXITCODE -eq 0 -and $ver -and [version]$ver -ge [version]"3.11") {
        $python = @($exe.Source) + $pyArgs
        Write-Host "Python $ver : $($exe.Source)"
        break
    }
}
if (-not $python) {
    throw "Chưa có Python 3.11+. Cài cho mọi user rồi mở lại PowerShell:  winget install Python.Python.3.12 --scope machine"
}

$mysql = (Get-Command mysql -ErrorAction SilentlyContinue).Source
if (-not $mysql) {
    $mysql = Get-ChildItem "$env:ProgramFiles\MySQL\MySQL Server *\bin\mysql.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $mysql) {
    throw "Chưa có MySQL Server 8. Cài theo docs/DEPLOY.md mục 1 (nhớ mật khẩu root), rồi chạy lại script."
}
Write-Host "MySQL: $mysql"

# ---------- 2. venv ----------
Write-Step "Tạo môi trường Python (server\.venv)"
$venvPy = Join-Path $serverDir ".venv\Scripts\python.exe"
if (-not (Test-Path $venvPy)) {
    $pyArgs = @($python | Select-Object -Skip 1)
    & $python[0] @pyArgs -m venv .venv
    if ($LASTEXITCODE -ne 0) { throw "Không tạo được .venv" }
}
& $venvPy -m pip install --disable-pip-version-check -q --upgrade pip
& $venvPy -m pip install --disable-pip-version-check -q -r requirements.txt
if ($LASTEXITCODE -ne 0) { throw "pip install lỗi, xem thông báo phía trên." }
Write-Host "Đã cài thư viện."

# ---------- 3. DB + .env ----------
Write-Step "Cơ sở dữ liệu và server\.env"
if (Test-Path ".env") {
    Write-Host "Đã có server\.env, giữ nguyên (muốn tạo lại thì xoá file này rồi chạy lại script)."
} else {
    $rootPw = Read-Host "Mật khẩu MySQL root (đặt lúc cài MySQL)" -AsSecureString
    $rootPlain = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($rootPw))
    $dbPw = New-RandomString 24
    $sql = @"
CREATE DATABASE IF NOT EXISTS duesoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'duesoon'@'localhost' IDENTIFIED BY '$dbPw';
ALTER USER 'duesoon'@'localhost' IDENTIFIED BY '$dbPw';
GRANT ALL PRIVILEGES ON duesoon.* TO 'duesoon'@'localhost';
FLUSH PRIVILEGES;
"@
    # Mật khẩu root đi qua biến môi trường, không nằm trên dòng lệnh (không lộ trong danh sách tiến trình).
    $env:MYSQL_PWD = $rootPlain
    try {
        $sql | & $mysql -u root -h localhost --batch
        $mysqlExit = $LASTEXITCODE
    } finally {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
        $rootPlain = $null
    }
    if ($mysqlExit -ne 0) { throw "MySQL báo lỗi (sai mật khẩu root hoặc MySQL chưa chạy). Chưa ghi .env." }

    $jwt = New-RandomString 64
    $envText = @"
# Tạo bởi scripts\setup_host.ps1 ngày $(Get-Date -Format yyyy-MM-dd). KHÔNG commit file này.
DATABASE_URL=mysql+pymysql://duesoon:$dbPw@localhost:3306/duesoon
JWT_SECRET=$jwt
JWT_EXPIRE_DAYS=7
"@
    # UTF-8 không BOM để python-dotenv đọc đúng dòng đầu.
    [IO.File]::WriteAllText((Join-Path $serverDir ".env"), $envText, (New-Object Text.UTF8Encoding $false))
    Write-Host "Đã tạo DB 'duesoon', user 'duesoon' và ghi server\.env (mật khẩu DB, JWT_SECRET ngẫu nhiên)."
}

# ---------- 4. Seed ----------
Write-Step "Nạp dữ liệu demo"
$env:PYTHONUTF8 = "1"
& $venvPy seed.py
if ($LASTEXITCODE -ne 0) { throw "seed.py lỗi: kiểm tra DATABASE_URL trong server\.env và MySQL có đang chạy không." }

# ---------- 5. Tự chạy + không ngủ ----------
if (-not $AllowSleep) {
    Write-Step "Tắt chế độ ngủ khi cắm điện"
    powercfg /change standby-timeout-ac 0
    Write-Host "Máy sẽ không tự ngủ khi cắm điện (thêm -AllowSleep để bỏ qua bước này)."
}

if ($NoTask) {
    Write-Host "`nBỏ qua task tự chạy. Chạy tay: powershell -ExecutionPolicy Bypass -File server\scripts\run_server.ps1"
    return
}
Write-Step "Cài task tự chạy server khi bật máy"
& (Join-Path $PSScriptRoot "install_task.ps1") -Port $Port

# ---------- 6. Kiểm tra ----------
Write-Step "Gọi thử http://127.0.0.1:$Port/health"
if (-not (Wait-DueSoonHealth $Port)) { throw "Server chưa trả lời sau 30 giây. Xem server\logs\server.log" }
Write-Host "Server chạy OK." -ForegroundColor Green

$svc = Get-CimInstance Win32_Service -Filter "Name='Cloudflared'" -ErrorAction SilentlyContinue
Write-Step "Việc còn lại: gắn hostname vào tunnel (luôn dùng 127.0.0.1, không dùng localhost)"
if (-not $svc) {
    Write-Host "Không thấy service Cloudflared trên máy này. Cài tunnel trước (docs/DEPLOY.md mục 2)."
} elseif ($svc.PathName -match "--token") {
    Write-Host "Tunnel quản lý trên dashboard -> làm theo docs/DEPLOY.md mục 2, cách A:"
    Write-Host "  Cloudflare One -> Networks -> Tunnels -> Public Hostname -> Add"
    Write-Host "  Service: HTTP  127.0.0.1:$Port"
} else {
    Write-Host "Tunnel quản lý bằng file config.yml -> làm theo docs/DEPLOY.md mục 2, cách B."
    Write-Host "  Thêm rule:  service: http://127.0.0.1:$Port"
}
Write-Host "Chưa có tên miền thì dùng tạm:  cloudflared tunnel --url http://127.0.0.1:$Port"
Write-Host "Xong thì mở https://<hostname>/health bằng 4G để kiểm tra."
