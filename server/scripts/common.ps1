# Hàm dùng chung cho các script máy host (dot-source: . "$PSScriptRoot\common.ps1"). Owner: Tú.

# Cổng mặc định của server trên máy host. Không dùng 8000 vì máy host có nhiều server khác chiếm cổng đó.
# (Máy dev vẫn chạy uvicorn ở 8000 như README.)
$DueSoonDefaultPort = 8765

function Get-DueSoonServerProcess([int]$Port = 0) {
    # Chỉ lấy uvicorn chạy bằng server\.venv của repo này (theo đường dẫn file exe), kèm tiến trình con
    # (python.exe trong venv trên Windows mở thêm một python thật). Server khác trên máy không bị đụng.
    # Port = 0: mọi cổng.
    $venvPy = Join-Path (Split-Path -Parent $PSScriptRoot) ".venv\Scripts\python.exe"
    $all = @(Get-CimInstance Win32_Process -Filter "Name='python.exe'" -ErrorAction SilentlyContinue)
    $roots = @($all | Where-Object {
        $_.ExecutablePath -and ($_.ExecutablePath -ieq $venvPy) -and
        $_.CommandLine -match "uvicorn app\.main:app" -and
        ($Port -eq 0 -or $_.CommandLine -match "--port $Port(\s|$)")
    })
    $rootIds = @($roots | ForEach-Object { [int]$_.ProcessId })
    $children = @($all | Where-Object { $rootIds -contains [int]$_.ParentProcessId })
    @($roots) + @($children)
}

function Stop-DueSoonServer([int]$Port = 0) {
    # Tắt vòng lặp run_server.ps1 -KeepAlive trước (nếu không nó bật lại server sau 5 giây).
    $runScript = [regex]::Escape((Join-Path $PSScriptRoot "run_server.ps1"))
    Get-CimInstance Win32_Process -Filter "Name='powershell.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match $runScript -and
                       ($Port -eq 0 -or $_.CommandLine -match "-Port $Port(\s|$)") -and
                       $_.ProcessId -ne $PID } |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    $procs = @(Get-DueSoonServerProcess $Port)
    $procs | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
    return $procs.Count
}

function Assert-PortFreeForDueSoon([int]$Port) {
    # Cổng đang bị chương trình khác giữ (IPv4 hay IPv6) thì dừng lại, tránh tunnel gõ nhầm cửa.
    $ours = @(Get-DueSoonServerProcess $Port | ForEach-Object { [int]$_.ProcessId })
    $others = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue |
        Where-Object { $ours -notcontains [int]$_.OwningProcess }
    if ($others) {
        $names = ($others | ForEach-Object {
            $p = Get-Process -Id $_.OwningProcess -ErrorAction SilentlyContinue
            "$($_.LocalAddress) ($($p.ProcessName), PID $($_.OwningProcess))"
        }) -join ", "
        throw "Cổng $Port đang bị chương trình khác dùng: $names. Chạy lại với -Port <cổng khác>."
    }
}

function Wait-DueSoonHealth([int]$Port, [int]$Seconds = 30) {
    for ($i = 0; $i -lt $Seconds; $i++) {
        try {
            $res = Invoke-RestMethod "http://127.0.0.1:$Port/health" -TimeoutSec 2
            if ($res.status -eq "ok") { return $true }
        } catch { Start-Sleep -Seconds 1 }
    }
    return $false
}
