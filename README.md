# DueSoon

App Android giúp sinh viên theo dõi hạn nộp bài tập. App hoạt động offline-first, nhắc nhở hằng ngày, và có **lớp học chung**: lớp trưởng đăng bài, cả lớp cùng nhận.

IT133IU – Mobile Application Development – Group Project 2026 · Tú, Toàn, Trí, Khôi, Đăng, Bảo

- **App:** Kotlin + Jetpack Compose (100%, không XML layout) + Material 3, MVVM, Hilt, Room, WorkManager, Retrofit
- **Server:** Python FastAPI + MySQL, JWT

## Trạng thái (24/12/2026)

| Phần | Trạng thái |
|---|---|
| Server (FastAPI + MySQL, JWT, API bài tập và lớp học, 62 test) | ✅ Xong, đang chạy online qua Cloudflare Tunnel (xem [Server và tài khoản demo](#server-và-tài-khoản-demo)) |
| Đăng nhập / đăng ký trong app | ✅ Gọi server thật |
| Danh sách, tìm kiếm, lọc, chi tiết, landscape | ✅ Đang dùng dữ liệu mẫu (`Fake*Repository`) |
| Repository thật + `SyncWorker` (đồng bộ với server) | ⏳ Trí, `TODO(Trí – tuần 3)` |
| Tối ưu UI + hiệu ứng Liquid Glass | ✅ Xong (làm mờ nền từ API 31, máy cũ hơn dùng nền bán trong suốt) |
| Ảnh cho report và slide, report, video | ⏳ Cả nhóm |

## Bắt đầu nhanh

### App Android
Yêu cầu: Android Studio bản mới (hỗ trợ AGP 9.4), SDK Platform **37**, JDK 17+ (dùng JBR đi kèm Android Studio).

1. Clone repo, mở thư mục gốc bằng Android Studio, chờ Gradle sync.
2. Chạy cấu hình `app` trên máy ảo (API 26+; nên dùng API 33+ để thử notification).
3. Hoặc dùng dòng lệnh:
   ```bash
   ./gradlew assembleDebug        # build APK debug
   ./gradlew testDebugUnitTest    # chạy unit test
   ```
   Nếu báo lỗi Java, đặt `JAVA_HOME` tới JBR của Android Studio (ví dụ `C:\Program Files\Android\Android Studio\jbr`).

#### Thử đăng nhập và đăng ký

Bản debug mặc định gọi FastAPI ở `http://10.0.2.2:8000/` trên máy ảo. Khi gửi form lần đầu trên Android 17 trở lên, cấp quyền **Thiết bị ở gần** để app kết nối máy chủ cục bộ. Server trong repo đã có đủ API: chạy server local (mục **Server** bên dưới), chạy `python seed.py`, rồi đăng nhập bằng [tài khoản demo](#server-và-tài-khoản-demo).

Để thử luồng xác thực khi chưa có backend, cài bản debug dùng API giả lập:

```bash
./gradlew -PuseFakeApi=true installDebug
```

Trên Windows, dùng `gradlew.bat -PuseFakeApi=true installDebug`. Bản demo cài riêng với ID `com.duesoon.fake`. Đăng ký bằng thông tin thử để vào app. Tài khoản giả chỉ tồn tại trong bộ nhớ của tiến trình. Dữ liệu bài tập và lớp học vẫn lấy từ `FakeAssignmentRepository` và `FakeCourseRepository`.

### Server
Yêu cầu: Python 3.11+ và MySQL 8. Cách tạo DB và user MySQL: xem [docs/DEPLOY.md](docs/DEPLOY.md), mục 1.

```bash
cd server
python -m venv .venv && .venv\Scripts\activate      # macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env                               # macOS/Linux: cp; rồi điền DATABASE_URL, JWT_SECRET
uvicorn app.main:app --reload                        # http://localhost:8000/docs
python seed.py                                       # nạp dữ liệu demo, chạy lại bao nhiêu lần cũng được
pytest                                               # luôn chạy trên SQLite tạm, không đụng MySQL
```
- Trên emulator, app gọi server local qua `http://10.0.2.2:8000/` (`BuildConfig.BASE_URL`, bản debug).
- Thiếu `JWT_SECRET` thì server không khởi động, đây là chủ ý. Chưa cài MySQL thì xoá dòng `DATABASE_URL` trong `.env`, server sẽ tự dùng SQLite `duesoon_dev.db` để thử nhanh.
- Danh sách API, JSON mẫu và quy tắc đồng bộ (`since`, "bản mới hơn thắng", quyền owner): [docs/API.md](docs/API.md). Swagger thử trực tiếp ở `/docs`.

## Tài liệu

| | |
|---|---|
| [docs/TONG_QUAN.md](docs/TONG_QUAN.md) | Dự án là gì, tính năng, kiến trúc |
| [docs/PHAN_CONG.md](docs/PHAN_CONG.md) | Phân công từng thành viên |
| [docs/GIAI_DOAN.md](docs/GIAI_DOAN.md) | 6 giai đoạn + mốc bàn giao |
| [docs/RANG_BUOC.md](docs/RANG_BUOC.md) | Quy tắc bắt buộc, checklist PR, quy tắc dùng AI |
| [docs/CAU_TRUC_CODE.md](docs/CAU_TRUC_CODE.md) | Cấu trúc code, mẫu màn hình, luồng dữ liệu |
| [docs/API.md](docs/API.md) | Danh sách API + JSON mẫu + quy tắc đồng bộ |
| [docs/DEPLOY.md](docs/DEPLOY.md) | Deploy server: máy host + Cloudflare Tunnel |
| [docs/AI_CONTEXT.md](docs/AI_CONTEXT.md) · [docs/PROMPTS.md](docs/PROMPTS.md) | Ngữ cảnh + prompt cho AI |
| [AGENTS.md](AGENTS.md) | Ngữ cảnh cho AI agent (tiếng Anh) |
| [AI_LOG.md](AI_LOG.md) | Nhật ký dùng AI (bắt buộc) |

## Quy trình làm việc

1. Tạo nhánh: `git checkout -b <ten>/<tinh-nang>` (ví dụ `khoi/list-filter`).
2. Làm theo mẫu `app/src/main/java/com/duesoon/example/`, tìm việc của mình bằng `grep -rn "TODO(<Tên>" app/src server`.
3. Trước khi mở PR, chạy:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   git ls-files | grep "res/layout"                                                            # phải rỗng
   grep -rnE "setContentView|findViewById|Fragment|RecyclerView|ViewBinding|DataBinding" app/src/main  # phải rỗng
   ```
4. Mở Pull Request vào `main`, điền checklist, chờ 1 người review.

<!-- TODO(Bảo – tuần 5): ảnh chụp màn hình, tài khoản demo, link server đã deploy. -->

## Ảnh chụp màn hình

| Màn hình | Dọc | Ngang |
|---|---|---|
| Bài tập | <img src="docs/images/bai_tap_doc.png" width="220" alt="Danh sách bài tập, màn dọc"> | <img src="docs/images/bai_tap_ngang.png" width="480" alt="Danh sách và chi tiết bài tập, màn ngang"> |
| Lớp học | <img src="docs/images/lop_hoc_doc.png" width="220" alt="Danh sách lớp học, màn dọc"> | <img src="docs/images/lop_hoc_ngang.png" width="480" alt="Danh sách lớp học, màn ngang"> |
| Chi tiết lớp | <img src="docs/images/chi_tiet_lop_doc.png" width="220" alt="Chi tiết lớp học, màn dọc"> | <img src="docs/images/chi_tiet_lop_ngang.png" width="480" alt="Chi tiết lớp học, màn ngang"> |

Màn bài tập trước và sau khi thêm hiệu ứng kính:

| Trước | Sau |
|---|---|
| <img src="docs/images/bai_tap_doc_truoc.png" width="220" alt="Danh sách bài tập trước khi thêm hiệu ứng kính"> | <img src="docs/images/bai_tap_doc.png" width="220" alt="Danh sách bài tập sau khi thêm hiệu ứng kính"> |

## Server và tài khoản demo

- URL server public: `https://public-diane-languages-processes.trycloudflare.com/` (bản release dùng URL này). Server chạy trên máy host của Tú qua Cloudflare quick tunnel, xem [docs/DEPLOY.md](docs/DEPLOY.md). Đây là địa chỉ `trycloudflare.com` nên **sẽ đổi nếu máy host khởi động lại**; khi đó Tú cập nhật lại trong repo. Kiểm tra server: `/health`, Swagger: `/docs`.
- Tài khoản demo do `python seed.py` tạo, mật khẩu chung `demo1234`:

| Email | Vai trò trong lớp demo |
|---|---|
| `tu.demo@example.com` | Owner lớp *Mobile App Development* (IT133IU), xem được tiến độ thành viên |
| `khoi.demo@example.com` | Thành viên, đã xong 1/4 bài lớp |
| `dang.demo@example.com` | Thành viên, đã xong 2/4 bài lớp |

- Mã tham gia lớp demo: `MAD26A`. Dữ liệu có 4 bài lớp (1 bài quá hạn, 1 bài đến hạn trong 24h) và 4 bài cá nhân. Hạn nộp được tính theo lúc chạy seed, nên trước khi quay video nên chạy lại `seed.py`.

## Thành viên

| Thành viên | Phụ trách |
|---|---|
| Tú | Backend và API |
| Toàn | Mạng và đăng nhập, tối ưu UI (Liquid Glass) |
| Trí | Dữ liệu và đồng bộ |
| Khôi | Danh sách bài tập |
| Đăng | Form và nhắc nhở |
| Bảo | Giao diện, điều hướng và lớp học chung |

## Nhật ký AI

Xem [AI_LOG.md](AI_LOG.md).
