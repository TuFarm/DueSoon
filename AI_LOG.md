# AI Usage Log – DueSoon

Đề bài **bắt buộc** khai báo việc dùng AI; file này sẽ được đưa vào Appendix của report.
Mỗi lần dùng AI (ChatGPT, Claude, Gemini, Copilot...), thêm **một dòng** vào bảng của mình.
AI chỉ được dùng cho code và tìm tài liệu, **không** dùng cho report hay slide.

Cột "Đã sửa / kiểm tra" ghi rõ mình đã chỉnh gì, test gì, hiểu gì. Thầy chấm chủ yếu ở cột này.

## Nhóm (dùng chung)

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-17 | Claude Code | Dựng boilerplate từ tài liệu phân công: cấu hình Gradle, khung package, mẫu `example`, Room, interface Repository + Fake, khung server FastAPI; viết tài liệu `docs/` | Toàn bộ repo ban đầu | Build `assembleDebug` + 2 unit test pass; `pytest` server pass; chạy 2 lệnh kiểm tra "không XML" ra rỗng. Trí và Bảo cần review và giải thích lại được. Văn bản trong `docs/`, `README.md`, `AGENTS.md` do AI soạn, KHÔNG chép vào report/slide |

## Tú

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-21 | Claude Code | GĐ1: tạo venv, sửa lỗi múi giờ (MySQL/SQLite trả thời gian không có múi giờ nên JSON thiếu `Z`), cho mỗi test chạy trên DB trống, chốt quy tắc đồng bộ và quyền trong `API.md` v1 | `server/app/models.py` (`UTCDateTime`), `server/app/schemas.py` (`UtcDatetime`), `server/tests/conftest.py`, `server/tests/test_time.py`, `docs/API.md` | Chạy thử thấy thời gian đọc ra từ DB thiếu múi giờ (lỗi có thật), sửa xong thêm 3 test múi giờ; `pytest` 5/5 pass, chạy 2 lần liên tiếp vẫn pass. JSON giữ nguyên hình dạng nên DTO của Toàn không phải sửa. Bước tạo DB/user MySQL do Tú tự chạy |
| 2026-12-21 | Claude Code | GĐ2: đăng ký/đăng nhập bcrypt + JWT, `get_current_user`; thay passlib bằng gọi thẳng `bcrypt` | `server/app/security.py`, `server/app/routers/auth.py`, `server/app/schemas.py`, `server/app/main.py`, `server/requirements.txt`, `server/tests/test_auth.py` | Thử thấy bcrypt ném lỗi khi mật khẩu > 72 byte (sẽ thành lỗi 500) nên chặn bằng 422. 16 test auth (gồm test bắt buộc sai mật khẩu → 401), tổng 21/21 pass. Chạy uvicorn thật: register → `/me` đúng, sai mật khẩu → 401. Thiếu `JWT_SECRET` thì server không khởi động |
| 2026-12-22 | Claude Code | GĐ3: API bài tập (`GET ?since`, upsert "bản mới hơn thắng", xoá mềm, trạng thái riêng từng người); thêm cột `server_updated_at` làm mốc đồng bộ theo giờ server | `server/app/routers/assignments.py`, `server/app/models.py`, `server/tests/test_assignments.py`, `docs/API.md` | Tư vấn của AI chỉ ra 2 lỗi thiết kế: bài sửa offline đẩy lên muộn bị máy khác bỏ sót, thành viên vào lớp muộn không thấy bài cũ. Đã sửa và có test cho cả hai. Thử phá từng quy tắc (bỏ điều kiện `joined_at`, lọc theo giờ điện thoại, bỏ "bản mới hơn thắng") thì đều có test fail. Lần đầu test "vào lớp muộn" không bắt được lỗi nên đã viết lại. 44/44 pass |
| 2026-12-22 | Claude Code | GĐ4: API lớp học (tạo lớp với join code 6 ký tự không trùng, tham gia bằng mã, danh sách lớp, thành viên + tiến độ, chỉ owner) | `server/app/routers/courses.py`, `server/app/schemas.py`, `server/tests/test_courses.py`, `docs/API.md` | 16 test, gồm test bắt buộc mã sai → 404, tham gia lần hai → 409, thành viên đăng bài → 403. Thử phá quy tắc "chỉ owner" và "không đếm bài đã xoá" thì có test fail. Đối chiếu `JoinCode.kt` của Bảo: cùng định dạng mã. 60/60 pass |
| 2026-12-22 | Claude Code | Rà nhánh của các bạn: phát hiện PR #6 xoá nhầm `server/.env.example`; khôi phục file và bỏ dòng ignore (Tú đồng ý cho AI push lên nhánh của Bảo) | `server/.env.example`, `.gitignore` (nhánh `bao/shared-classes-ui`) | Sau khi sửa, PR #6 không còn xoá file nào. Liệt kê 3 chỗ `FakeApiService` khác spec để báo Toàn |
| 2026-12-22 | Claude Code | GĐ5: dữ liệu demo (3 tài khoản, lớp `MAD26A`, 8 bài), `render.yaml`, mẫu URL MySQL có TLS. Tìm hiểu Cloudflare Workers: gói free chỉ 10 ms CPU/request, không đủ cho bcrypt | `server/seed.py`, `server/tests/test_seed.py`, `render.yaml`, `server/.env.example`, `server/app/database.py` | Seed chạy 2 lần không nhân đôi dữ liệu, id giữ nguyên. Đăng nhập tài khoản demo, xem lớp và tiến độ đúng. Kiểm tra SQLAlchemy đọc được `ssl_ca` trong URL. 62/62 pass |
| 2026-12-22 | Claude Code | Script chạy server trên máy host qua Cloudflare Tunnel, tự chạy khi khởi động, hướng dẫn deploy | `server/scripts/run_server.ps1`, `server/scripts/install_task.ps1`, `docs/DEPLOY.md`, `.gitignore` | Chạy thử `-KeepAlive`: `/health` ok, giết tiến trình thì 5 giây sau tự bật lại, chỉ nghe ở `127.0.0.1`, log ghi đúng file. `install_task.ps1` cần quyền Admin nên mới kiểm tra cú pháp, chưa chạy thật. Chưa deploy (miền tạm `duesoon.example.com`) |
| 2026-12-22 | Claude Code | GĐ6: phần server trong README + tài khoản demo, CI chạy `pytest`, chặn `pytest` lỡ chạy trên DB thật; soạn commit và mô tả PR #7 | `README.md`, `docs/CAU_TRUC_CODE.md`, `docs/API.md`, `.github/workflows/server-tests.yml`, `server/tests/conftest.py` | Trước đây terminal có sẵn `DATABASE_URL` thì `pytest` sẽ xoá bảng MySQL thật, đã sửa và thử lại với URL giả. 62/62 pass trên Python 3.14 và 3.12 (venv sạch). CI của PR #7: Android và pytest đều pass. Văn bản trong `docs/` và README do AI soạn, KHÔNG chép vào report |
| 2026-12-23 | Claude Code | Script cài server lên máy host mới chỉ với một lệnh (venv, DB + user MySQL, `.env` với mật khẩu và JWT_SECRET ngẫu nhiên, seed, task tự chạy, kiểm tra `/health`) và script cập nhật code; mục cài nhanh trong hướng dẫn deploy | `server/scripts/setup_host.ps1`, `server/scripts/update_server.ps1`, `docs/DEPLOY.md`, `docs/CAU_TRUC_CODE.md` | Kiểm tra cú pháp PowerShell 5.1 (0 lỗi). Chạy thử trên máy dev: tìm đúng Python và `mysql.exe`, chuỗi ngẫu nhiên chỉ có chữ và số. Cả hai script cần quyền Admin và máy host nên chưa chạy trọn vẹn |
| 2026-12-24 | Claude Code | Sửa lỗi 502 khi mở tunnel trên máy host: cloudflared gọi `localhost:8000`, mà trên máy host cổng này (phía IPv6) bị server khác chiếm. Đổi cổng mặc định của máy host sang 8765, tunnel trỏ vào `127.0.0.1`, script chỉ tắt đúng server DueSoon (nhận diện theo file python trong `.venv`) | `server/scripts/common.ps1`, `install_task.ps1`, `run_server.ps1`, `setup_host.ps1`, `update_server.ps1`, `docs/DEPLOY.md`, `docs/CAU_TRUC_CODE.md` | Đọc log cloudflared (lỗi `EOF` ở origin). Chạy thử trên máy dev: server lên ở 8765, nhận đúng 2 tiến trình DueSoon, báo lỗi khi cổng bị chương trình khác chiếm qua IPv6, lệnh tắt chỉ tắt server DueSoon và chương trình khác vẫn chạy. Cú pháp PowerShell 0 lỗi |
| 2026-12-24 | Claude Code | Kiểm tra server public qua quick tunnel và thay miền tạm `duesoon.example.com` bằng địa chỉ thật trong app và tài liệu | `app/build.gradle.kts` (dòng `BASE_URL` release), `README.md`, `docs/API.md`, `docs/DEPLOY.md` | Từ máy dev gọi qua Internet: `/health` ok, đăng nhập tài khoản demo nhận được JWT, `/assignments` trả về 6 bài, `/courses` có lớp `MAD26A`, `/docs` 200. `BuildConfig.BASE_URL` của bản release sinh ra đúng địa chỉ mới |
| | | **Tú tự ghi:** những gì đã đọc lại và giải thích được (ví dụ: vì sao dùng giờ server cho `since`, cách JWT được kiểm tra, vì sao bcrypt giới hạn 72 byte), chỗ đã tự sửa hoặc tự thử trên Swagger | | |

## Toàn

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-21 | Codex | Đối chiếu DTO, triển khai Retrofit, API giả lập, đăng nhập và đăng ký, lưu phiên, xử lý 401, banner mất mạng và Snackbar thử lại | `data/remote/`, `auth/`, `di/NetworkModule.kt`, `ui/components/`, `navigation/AppNavHost.kt`, cấu hình debug, `strings.xml` và các test tương ứng | Build debug và 40/40 unit test qua, gồm 20 test mới. Kiểm tra trên Pixel 7 API 37 ở cả hai hướng, mất mạng, thử lại, đăng ký, đăng xuất, đăng nhập lại và mở lại app với API giả lập. Bổ sung quyền mạng cục bộ cho bản debug. FastAPI trong repo nhận cả hai yêu cầu xác thực và trả 501, cần kiểm tra lại luồng thành công khi backend hoàn tất. |

## Trí

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| | | | | |

## Khôi

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-21 | Antigravity (Gemini) | Triển khai hàm thuần lọc/sắp xếp bài tập, thẻ `AssignmentCard`, màn hình danh sách (`SearchField`, `FilterRow`, `ListViewModel`, `ListUiState`), khung chi tiết `AssignmentDetailPane` và bố cục thích ứng dọc/ngang bằng `ListDetailPaneScaffold` kèm unit test | `assignments/`, `res/values/strings.xml`, `test/.../assignments/` | Build `assembleDebug` và chạy `testDebugUnitTest` đạt 53/53 unit test PASS (gồm 13 test mới cho `filterAssignments`, `resolveDueDisplay` và `ListViewModel`). Rà soát recomposition (`@Immutable`, `remember`, mốc thời gian theo phút), lưu bài đang chọn qua `SavedStateHandle`, tối ưu cuộn chiều dọc cho màn hình ngang (`enterAlwaysScrollBehavior`), chuyển toàn bộ thông báo sang `strings.xml` và kiểm tra 2 lệnh cấm XML layout / từ khoá bị cấm đều ra rỗng. |

## Đăng

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-20 | ChatGPT | Triển khai form, kiểm tra dữ liệu, cài đặt, lịch nhắc, notification và unit test | editor/, settings/, reminder/, test/.../editor/, test/.../reminder/ | Đã build ứng dụng thành công trên máy cá nhân. Kiểm thử trực tiếp trên máy ảo Pixel 10 API 37.2: form nhập liệu, thông báo lỗi, chọn ngày giờ, mở form chỉnh sửa, Settings, DataStore, thông báo và xác nhận đăng xuất. |
| 2026-12-20 | ChatGPT | Đối chiếu tài liệu Markdown; bổ sung interface SettingsRepository và Hilt binding, Snackbar thử lại, kiểm tra quyền khi quay lại màn hình, kiểm thử EditorViewModel và chuyển đổi ngày giờ UTC | editor/, settings/, reminder/, test/.../editor/ | Đã chạy assembleDebug và testDebugUnitTest thành công. Tổng cộng 20/20 Unit Test PASS, trong đó 18/18 test thuộc phần Đăng. Đã kiểm tra không có XML layout và từ khóa bị cấm. Giao diện landscape hiển thị đúng hai cột. |
| 2026-12-20 | ChatGPT | Hỗ trợ kiểm thử trên máy ảo, xử lý cấu hình Android SDK, hướng dẫn Git và chỉnh sửa nhãn nút kiểm tra thông báo | SettingsScreen.kt, cấu hình SDK cục bộ | Đã tự cấu hình SDK, chạy ứng dụng, kiểm tra thông báo thực tế trên thanh thông báo Android, kiểm tra lưu giờ nhắc, xác nhận đăng xuất. Giữ nguyên BuildConfig.DEBUG. Việc điều hướng từ notification, xóa token thật và kiểm thử lịch nhắc tự động cần tiếp tục khi tích hợp nhóm. |

## Bảo

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-22 | Codex | Điều hướng liên kết thông báo đến chi tiết bài tập, lưu liên kết chờ khi chưa đăng nhập | `MainActivity.kt`, `navigation/AssignmentDeepLink.kt`, `navigation/AppNavHost.kt`, `test/.../navigation/AssignmentDeepLinkTest.kt` | Build và 62 unit test đạt. Đã mở liên kết mẫu trên máy ảo khi app đang chạy và khi khởi động mới. Cần thử nhấn thông báo thực tế. |
| 2026-12-22 | Codex | Tinh chỉnh màu nền, thẻ bài tập, ô tìm kiếm, thẻ lớp và độ tương phản thanh trạng thái | `MainActivity.kt`, `ui/theme/`, `assignments/AssignmentCard.kt`, `assignments/SearchField.kt`, `courses/CoursesScreen.kt` | Build và unit test đạt; đã xem danh sách bài tập trên máy ảo. Bảo cần rà lại giao diện và giải thích thay đổi. |
| 2026-12-20 | Codex + Stringers | Thiết kế lại màn hình danh sách bài tập theo Azure Fanfold, thích ứng sang Compose/Material 3 | `DESIGN.md`, `app/src/main/java/com/duesoon/assignments/*`, `app/src/main/java/com/duesoon/navigation/AppNavHost.kt`, `app/src/main/java/com/duesoon/settings/SettingsScreen.kt`, `app/src/main/java/com/duesoon/MainActivity.kt`, `app/src/main/java/com/duesoon/ui/theme/*`, `app/src/main/res/values/strings.xml` | Giữ add/edit, lọc, tìm kiếm, đánh dấu hoàn thành; thêm dark mode có công tắc và lưu tùy chọn, light mặc định; có preview portrait/landscape; `assembleDebug` pass. Bảo cần rà UI và giải thích luồng state. |
| 2026-12-20 | Codex | Hoàn thiện tạo/tham gia lớp, chi tiết lớp, tiến độ thành viên và unit test join code / lỗi 404, 409 | `app/src/main/java/com/duesoon/courses/*`, `app/src/test/java/com/duesoon/courses/*`, `.gitignore` | Đã chạy `testDebugUnitTest assembleDebug` thành công; kiểm tra mã hợp lệ, lớp không tìm thấy, và đã là thành viên. Bảo cần rà luồng và giải thích cách xử lý lỗi. |
| 2026-12-20 | Codex | Đối chiếu phần việc Bảo với kế hoạch nhóm; hoàn thiện icon, README skeleton và workflow PR | `README.md`, `.github/workflows/android-tests.yml`, `app/src/main/res/drawable/ic_launcher_*.xml`, `.gitignore` | `testDebugUnitTest assembleDebug` pass; đã xác nhận skill Stringers và lockfile bị ignore. README chỉ thêm headings/placeholders theo quy định; report không được tạo. |
| 2026-12-20 | Codex + Stringers | Tinh chỉnh nhận diện DueSoon và phân cấp thị giác màn hình bài tập | `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/drawable/ic_duesoon_mark.xml`, `app/src/main/java/com/duesoon/assignments/AssignmentListScreen.kt`, `app/src/main/java/com/duesoon/ui/components/DueSoonComponents.kt` | Dùng biểu tượng xếp lớp giấy theo Azure Fanfold, thêm thẻ hạn gần nhất từ dữ liệu thật, kiểm tra lại `testDebugUnitTest assembleDebug`. |
| | | | | |
