# Deploy server: máy host + Cloudflare Tunnel

> Người phụ trách: **Tú**. Tài liệu kỹ thuật nội bộ, không chép vào report.

```
App Android ──HTTPS──> Cloudflare ──tunnel──> cloudflared (máy host) ──> http://127.0.0.1:8765 (uvicorn) ──> MySQL (máy host)
```

- Server chỉ nghe ở `127.0.0.1`: từ Internet chỉ vào được qua tunnel (có HTTPS), MySQL không lộ ra ngoài.
- **Server phải chạy trên cùng máy với `cloudflared`.**
- Không cần mở port trên router, không cần IP tĩnh.
- **Cổng 8765, không phải 8000:** máy dev chạy uvicorn ở 8000 (README), còn trên máy host thì cổng 8000 hay bị server khác chiếm, kể cả chỉ chiếm phía IPv6 `[::1]:8000`. Vì vậy script trên máy host mặc định dùng **8765**, và tunnel luôn trỏ vào **`127.0.0.1`**, không dùng `localhost`. Trên Windows `localhost` có thể được hiểu là `::1`, khi đó cloudflared báo `Unable to reach the origin service ... EOF` và trình duyệt thấy lỗi 502.
- `render.yaml` được giữ lại làm phương án dự phòng, không dùng trong cách này.

**Địa chỉ đang dùng:** `https://public-diane-languages-processes.trycloudflare.com/` (quick tunnel, cách C ở mục 2), trùng với `BASE_URL` bản release trong `app/build.gradle.kts`.
`example.com` là miền dành riêng cho ví dụ, không ai đăng ký được, nên chưa gọi tới server nào cả.
Khi tunnel chạy lại (địa chỉ đổi) hoặc chuyển sang tên miền riêng, **tìm và thay `public-diane-languages-processes.trycloudflare.com` trong cả repo** (app, README, `docs/API.md`, file này) bằng địa chỉ mới. Các ví dụ bên dưới ghi `duesoon.<miền-của-bạn>` là cho trường hợp có tên miền riêng.

---

## 0. Cài nhanh trên máy mới (khuyên dùng)

Máy host chạy Windows, đã có Cloudflare Tunnel. Mọi lệnh chạy trong **PowerShell "Run as Administrator"**.

**Bước 1. Cài phần mềm cần có** (bỏ qua cái nào đã có):
```powershell
winget install Git.Git
winget install Python.Python.3.12 --scope machine      # cài cho mọi user: task chạy bằng SYSTEM vẫn dùng được
```
MySQL: tải **MySQL Installer** ở https://dev.mysql.com/downloads/installer/ → chọn *Server only* → đặt **mật khẩu root** (ghi lại) → để mặc định *Configure MySQL Server as a Windows Service* và *Start at System Startup*.

Cài xong thì **đóng và mở lại PowerShell** để nhận PATH mới.

**Bước 2. Lấy code:**
```powershell
cd C:\
git clone https://github.com/TuFarm/DueSoon.git
cd C:\DueSoon
```

**Bước 3. Chạy script cài đặt** (chỉ hỏi một câu: mật khẩu MySQL root):
```powershell
powershell -ExecutionPolicy Bypass -File server\scripts\setup_host.ps1
```
Script tự làm: tạo `server\.venv` và cài thư viện → tạo DB và user `duesoon` (mật khẩu ngẫu nhiên) → ghi `server\.env` (JWT_SECRET ngẫu nhiên) → `seed.py` → cài task tự chạy server khi bật máy → tắt chế độ ngủ khi cắm điện → gọi thử `/health` → cho biết tunnel quản lý kiểu nào (cách A hay B ở mục 2).
Chạy lại script bao nhiêu lần cũng được. `server\.env` đã có thì giữ nguyên.

**Bước 4. Gắn hostname vào tunnel:** làm theo mục 2 (script đã in ra nên dùng cách nào), Service `http://127.0.0.1:8765`.

**Bước 5. Kiểm tra từ ngoài** (mục 4), rồi thay địa chỉ trong repo như ghi ở đầu file.

**Cập nhật khi main có code mới:**
```powershell
cd C:\DueSoon
powershell -ExecutionPolicy Bypass -File server\scripts\update_server.ps1
```

Các mục 1 và 3 bên dưới là cách làm tay, tương đương những gì script đã làm. Chỉ cần đọc khi script báo lỗi.

## 1. Chuẩn bị máy host (làm tay)

Cần cài: Python 3.11+, MySQL 8, Git.

```powershell
git clone https://github.com/TuFarm/DueSoon.git
cd DueSoon\server
python -m venv .venv
.venv\Scripts\pip install -r requirements.txt
```

**MySQL:** mở `mysql -u root -p` rồi tạo DB riêng, dùng mật khẩu mạnh, không dùng `duesoon/duesoon`:
```sql
CREATE DATABASE duesoon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'duesoon'@'localhost' IDENTIFIED BY '<mật-khẩu-mạnh>';
GRANT ALL PRIVILEGES ON duesoon.* TO 'duesoon'@'localhost';
```

**File `server\.env`:** copy từ `.env.example`. File này không bao giờ commit.
```
DATABASE_URL=mysql+pymysql://duesoon:<mật-khẩu-mạnh>@localhost:3306/duesoon
JWT_SECRET=<chuỗi ngẫu nhiên: python -c "import secrets; print(secrets.token_urlsafe(48))">
JWT_EXPIRE_DAYS=7
```
Mật khẩu có ký tự `@ : / # ?` thì phải mã hoá URL, ví dụ `@` thành `%40`.

**Chạy thử và nạp dữ liệu demo:**
```powershell
powershell -ExecutionPolicy Bypass -File scripts\run_server.ps1     # Ctrl+C để dừng
# mở cửa sổ khác:
curl.exe http://127.0.0.1:8765/health      # {"status":"ok"}
.venv\Scripts\python seed.py               # 3 tài khoản demo + lớp MAD26A
```

**Không cho máy ngủ:** vào Settings → System → Power → Sleep đặt *Never*, hoặc chạy `powercfg /change standby-timeout-ac 0`.

## 2. Gắn API vào tunnel đang có

Trước hết xem tunnel đang được quản lý theo kiểu nào. Mở PowerShell trên máy host:
```powershell
(Get-CimInstance Win32_Service -Filter "Name='Cloudflared'").PathName
```
- Kết quả có `--token` (hoặc tunnel được tạo trên web): tunnel **quản lý trên dashboard**, làm theo **cách A**.
- Kết quả có `--config ...config.yml` (hoặc trên dashboard tunnel ghi *Locally managed*): tunnel **quản lý bằng file**, làm theo **cách B**.

### Cách A – dashboard
1. Vào [Cloudflare One](https://one.dash.cloudflare.com/), chọn **Networks → Tunnels**, chọn tunnel đang chạy.
2. Mở tab **Public Hostname** (giao diện mới gọi là *Published application routes*) và bấm **Add**:
   - Subdomain: `duesoon`, Domain: chọn miền của bạn. Hostname này thay cho địa chỉ trycloudflare trong repo.
   - Service: Type **HTTP**, URL `127.0.0.1:8765` (không dùng `localhost`, xem lưu ý về cổng bên dưới). Chọn **HTTP**, không chọn HTTPS: cloudflared nói chuyện với uvicorn trong máy bằng HTTP thường.
3. Bấm Save. Cloudflare tự tạo bản ghi DNS và tự cập nhật cấu hình cho cloudflared, không cần khởi động lại gì.

### Cách B – file `config.yml`
Thêm một rule **phía trên** dòng `- service: http_status:404` (rule chặn cuối cùng):
```yaml
ingress:
  - hostname: duesoon.<miền-của-bạn>
    service: http://127.0.0.1:8765
  # ... các hostname đang có giữ nguyên ...
  - service: http_status:404
```
Sau đó:
```powershell
cloudflared tunnel ingress validate
cloudflared tunnel route dns <tên-tunnel> duesoon.<miền-của-bạn>
Restart-Service Cloudflared        # Linux: sudo systemctl restart cloudflared
```

### Cách C – chưa có tên miền: quick tunnel `trycloudflare.com`
```powershell
cloudflared tunnel --url http://127.0.0.1:8765
```
Log sẽ in địa chỉ dạng `https://xxx.trycloudflare.com`. Giữ cửa sổ này mở, tắt là mất tunnel.
- **Địa chỉ đổi mỗi lần cloudflared chạy lại** (kể cả khi máy restart), nên phải sửa `BASE_URL` trong `app/build.gradle.kts` và build lại app. Mỗi người chỉ sửa trên máy mình, không commit địa chỉ tạm.
- Không có cam kết uptime. Chỉ dùng để thử và quay demo.
- Trong log có `Settings: map[... url:http://127.0.0.1:8765]` là trỏ đúng.

## 3. Cho server tự chạy khi bật máy

Mở PowerShell bằng **Run as Administrator**, đứng ở thư mục `DueSoon\server`:
```powershell
powershell -ExecutionPolicy Bypass -File scripts\install_task.ps1        # cài và chạy ngay
powershell -ExecutionPolicy Bypass -File scripts\install_task.ps1 -Uninstall
```
- Task chạy bằng tài khoản SYSTEM, nên không cần đăng nhập Windows. Server tắt bất ngờ thì 5 giây sau tự bật lại.
- Log nằm ở `server\logs\server.log`. Khi file quá 10 MB, bản cũ được đổi tên thành `server.log.old`.
- Cổng khác 8765: thêm `-Port <cổng>` khi chạy `install_task.ps1` (hoặc `setup_host.ps1`) và sửa URL trên tunnel. `update_server.ps1` tự đọc cổng từ task.

<details><summary>Máy host chạy Linux (systemd)</summary>

`/etc/systemd/system/duesoon.service`:
```ini
[Unit]
Description=DueSoon API
After=network-online.target mysql.service

[Service]
WorkingDirectory=/opt/DueSoon/server
ExecStart=/opt/DueSoon/server/.venv/bin/python -m uvicorn app.main:app --host 127.0.0.1 --port 8765
Restart=always
RestartSec=5
User=duesoon

[Install]
WantedBy=multi-user.target
```
Rồi chạy `sudo systemctl enable --now duesoon` và xem log bằng `journalctl -u duesoon -f`.
</details>

## 4. Kiểm tra từ bên ngoài

Dùng điện thoại tắt Wi-Fi (chạy 4G) hoặc một máy khác:
```
https://public-diane-languages-processes.trycloudflare.com/health  -> {"status":"ok"}
https://public-diane-languages-processes.trycloudflare.com/docs    -> Swagger, thử Authorize với tài khoản demo
```

## 5. Cấu hình Cloudflare dễ chặn app

App gửi request bằng OkHttp chứ không phải trình duyệt, nên một số tính năng bảo vệ của Cloudflare sẽ trả về **trang HTML** thay vì JSON. Bên app sẽ thấy lỗi 403 hoặc lỗi đọc JSON, trong khi mở trên trình duyệt vẫn bình thường.

| Thấy gì | Nguyên nhân | Cách sửa |
|---|---|---|
| Mở `/docs` trên trình duyệt bị hỏi đăng nhập Cloudflare | Có **Access application** phủ hostname này, ví dụ `*.<miền-của-bạn>` | Không đặt API sau Access, hoặc thêm policy **Bypass** cho hostname của API |
| App nhận 403, trình duyệt vẫn chạy | **Bot Fight Mode** (Security → Bots) | Tắt Bot Fight Mode cho zone này (gói free không tạo ngoại lệ riêng được) |
| Mọi request bị "Checking your browser" | **Under Attack Mode** hoặc Security Level quá cao | Tắt Under Attack, để Security Level mặc định |

HTTPS do Cloudflare lo, nên bản release của app dùng `https://` và **không cần** bật cleartext HTTP.

## 6. Báo cho nhóm

- **Toàn:** `BASE_URL` bản release trong `app/build.gradle.kts` là `https://public-diane-languages-processes.trycloudflare.com/`. Tú cập nhật chuỗi này khi địa chỉ đổi. Muốn thử bản debug trên điện thoại thật (không có `10.0.2.2`) thì dùng tạm URL này trên máy mình, không commit.
- **Mọi người:** tài khoản demo là `tu.demo@example.com`, `khoi.demo@example.com`, `dang.demo@example.com`, mật khẩu `demo1234`. Mã lớp là `MAD26A`.

## 7. Cập nhật server khi có code mới

Cách nhanh: `server\scripts\update_server.ps1` (mục 0). Script làm đúng các bước dưới đây:
```powershell
cd DueSoon ; git pull
server\.venv\Scripts\pip install -r server\requirements.txt
# Tắt python của DueSoon, vòng lặp của task sẽ bật lại bản mới sau 5 giây.
# KHÔNG tắt theo cổng: máy host có thể có server khác cùng cổng.
Get-CimInstance Win32_Process -Filter "Name='python.exe'" | Where-Object { $_.ExecutablePath -like "*\DueSoon\server\.venv\*" } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
```
**Đổi cấu trúc bảng** (thêm hoặc đổi cột trong `models.py`): `create_all` không tự sửa bảng đã có. Với đồ án thì xoá và tạo lại DB (`DROP DATABASE duesoon; CREATE DATABASE ...`), rồi chạy lại `seed.py`.

## 8. Trước khi quay video và trước hạn nộp

1. Mở `/health` của địa chỉ đang dùng trên 4G. Nếu tunnel đã chạy lại thì địa chỉ đã đổi: thay địa chỉ mới trong repo và build lại app.
2. Chạy lại `server\.venv\Scripts\python server\seed.py`. Hạn nộp của bài demo được tính lại theo giờ hiện tại, nên lúc quay sẽ có bài "sắp đến hạn trong 24h".
3. Xem `server\logs\server.log` không có lỗi lạ.
