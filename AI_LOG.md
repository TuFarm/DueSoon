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
| | | | | |

## Toàn

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-21 | Codex | Đối chiếu DTO, triển khai Retrofit, API giả lập, đăng nhập và đăng ký, lưu phiên, xử lý 401, banner mất mạng và Snackbar thử lại | `data/remote/`, `auth/`, `di/NetworkModule.kt`, `ui/components/`, `navigation/AppNavHost.kt`, cấu hình debug, `strings.xml` và các test tương ứng | Build debug và 40/40 unit test qua, gồm 20 test mới. Kiểm tra trên Pixel 7 API 37 ở cả hai hướng, mất mạng, thử lại, đăng ký, đăng xuất, đăng nhập lại và mở lại app với API giả lập. Bổ sung quyền mạng cục bộ cho bản debug. FastAPI trong repo nhận cả hai yêu cầu xác thực và trả 501, cần kiểm tra lại luồng thành công khi backend hoàn tất. |

## Trí

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-23 | Claude | Viết Repository thật, đồng bộ (SyncEngine, SyncWorker, SyncScheduler), báo bài mới của lớp, syncStatus, DAO giả và 3 test Repository | `data/local/*Dao.kt`, `data/repo/*`, `sync/*`, `di/SyncModule.kt`, `di/RepositoryModule.kt`, `DueSoonApp.kt`, test | (Trí điền sau khi build và đọc lại code) |
| 2026-12-23 | Claude Code | Áp patch phần dữ liệu và đồng bộ vào nhánh `tri/data-sync`, build và chạy test, viết lại comment của patch bằng tiếng Anh ngắn gọn, bỏ một dòng thừa trong test gây cảnh báo biên dịch | Các file ở dòng trên | Patch áp không xung đột. `testDebugUnitTest assembleDebug` đạt 65/65 test, gồm 3 test Repository bắt buộc; 2 lệnh kiểm tra "không XML" ra rỗng. Không đổi logic của patch. Chưa chạy trên máy ảo và chưa thử với server thật; Trí cần tự kiểm tra và đọc lại code. |
| 2026-12-24 | Claude | Sửa 3 lỗi đồng bộ: xoá dữ liệu cũ khi tài khoản khác đăng nhập, không dồn thông báo khi vào lớp mới, báo được bài đầu tiên của lớp; thêm 4 test | `sync/*`, `data/local/AssignmentDao.kt`, test | (Trí điền sau khi build và đọc lại code) |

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
