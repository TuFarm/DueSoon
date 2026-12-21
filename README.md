# DueSoon

App Android giúp sinh viên theo dõi hạn nộp bài tập. App hoạt động offline-first, nhắc nhở hằng ngày, và có **lớp học chung**: lớp trưởng đăng bài, cả lớp cùng nhận.

IT133IU – Mobile Application Development – Group Project 2026 · Tú, Toàn, Trí, Khôi, Đăng, Bảo

- **App:** Kotlin + Jetpack Compose (100%, không XML layout) + Material 3, MVVM, Hilt, Room, WorkManager, Retrofit
- **Server:** Python FastAPI + MySQL, JWT

> [TODO: nhóm cập nhật trạng thái triển khai trước khi công bố repo.]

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

Bản debug mặc định gọi FastAPI ở `http://10.0.2.2:8000/` trên máy ảo. Khi gửi form lần đầu trên Android 17 trở lên, cấp quyền **Thiết bị ở gần** để app kết nối máy chủ cục bộ. Hai endpoint đăng nhập và đăng ký trong repo hiện trả HTTP 501.

Để thử luồng xác thực khi chưa có backend, cài bản debug dùng API giả lập:

```bash
./gradlew -PuseFakeApi=true installDebug
```

Trên Windows, dùng `gradlew.bat -PuseFakeApi=true installDebug`. Bản demo cài riêng với ID `com.duesoon.fake`. Đăng ký bằng thông tin thử để vào app. Tài khoản giả chỉ tồn tại trong bộ nhớ của tiến trình. Dữ liệu bài tập và lớp học vẫn lấy từ `FakeAssignmentRepository` và `FakeCourseRepository`.

### Server
```bash
cd server
python -m venv .venv && .venv\Scripts\activate      # macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env                               # macOS/Linux: cp; rồi điền DATABASE_URL, JWT_SECRET
uvicorn app.main:app --reload                        # http://localhost:8000/docs
pytest                                               # chạy test server
```
Trên emulator, app gọi server local qua `http://10.0.2.2:8000/` (`BuildConfig.BASE_URL`, bản debug).

## Tài liệu

| | |
|---|---|
| [docs/TONG_QUAN.md](docs/TONG_QUAN.md) | Dự án là gì, tính năng, kiến trúc |
| [docs/PHAN_CONG.md](docs/PHAN_CONG.md) | Phân công từng thành viên |
| [docs/GIAI_DOAN.md](docs/GIAI_DOAN.md) | 6 giai đoạn + mốc bàn giao |
| [docs/RANG_BUOC.md](docs/RANG_BUOC.md) | Quy tắc bắt buộc, checklist PR, quy tắc dùng AI |
| [docs/CAU_TRUC_CODE.md](docs/CAU_TRUC_CODE.md) | Cấu trúc code, mẫu màn hình, luồng dữ liệu |
| [docs/API.md](docs/API.md) | Danh sách API + JSON mẫu |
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
| Bài tập | [TODO] | [TODO] |
| Lớp học | [TODO] | [TODO] |
| Chi tiết lớp | [TODO] | [TODO] |

## Server và tài khoản demo

- URL server public: [TODO: Tú bổ sung sau khi deploy]
- Tài khoản demo: [TODO: Tú bổ sung sau khi seed dữ liệu]

## Thành viên

| Thành viên | Phụ trách |
|---|---|
| Tú | Backend và API |
| Toàn | Mạng và đăng nhập |
| Trí | Dữ liệu và đồng bộ |
| Khôi | Danh sách bài tập |
| Đăng | Form và nhắc nhở |
| Bảo | Giao diện, điều hướng và lớp học chung |

## Nhật ký AI

Xem [AI_LOG.md](AI_LOG.md).
