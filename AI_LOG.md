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
| | | | | |

## Trí

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| | | | | |

## Khôi

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| | | | | |

## Đăng

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| | | | | |

## Bảo

| Ngày | Công cụ | Dùng làm gì | File liên quan | Đã sửa / kiểm tra |
|---|---|---|---|---|
| 2026-12-20 | Codex + Stringers | Thiết kế lại màn hình danh sách bài tập theo Azure Fanfold, thích ứng sang Compose/Material 3 | `DESIGN.md`, `app/src/main/java/com/duesoon/assignments/*`, `app/src/main/java/com/duesoon/navigation/AppNavHost.kt`, `app/src/main/java/com/duesoon/settings/SettingsScreen.kt`, `app/src/main/java/com/duesoon/MainActivity.kt`, `app/src/main/java/com/duesoon/ui/theme/*`, `app/src/main/res/values/strings.xml` | Giữ add/edit, lọc, tìm kiếm, đánh dấu hoàn thành; thêm dark mode có công tắc và lưu tùy chọn, light mặc định; có preview portrait/landscape; `assembleDebug` pass. Bảo cần rà UI và giải thích luồng state. |
| 2026-12-20 | Codex | Hoàn thiện tạo/tham gia lớp, chi tiết lớp, tiến độ thành viên và unit test join code / lỗi 404, 409 | `app/src/main/java/com/duesoon/courses/*`, `app/src/test/java/com/duesoon/courses/*`, `.gitignore` | Đã chạy `testDebugUnitTest assembleDebug` thành công; kiểm tra mã hợp lệ, lớp không tìm thấy, và đã là thành viên. Bảo cần rà luồng và giải thích cách xử lý lỗi. |
| 2026-12-20 | Codex | Đối chiếu phần việc Bảo với kế hoạch nhóm; hoàn thiện icon, README skeleton và workflow PR | `README.md`, `.github/workflows/android-tests.yml`, `app/src/main/res/drawable/ic_launcher_*.xml`, `.gitignore` | `testDebugUnitTest assembleDebug` pass; đã xác nhận skill Stringers và lockfile bị ignore. README chỉ thêm headings/placeholders theo quy định; report không được tạo. |
| 2026-12-20 | Codex + Stringers | Tinh chỉnh nhận diện DueSoon và phân cấp thị giác màn hình bài tập | `app/src/main/res/drawable/ic_launcher_foreground.xml`, `app/src/main/res/drawable/ic_duesoon_mark.xml`, `app/src/main/java/com/duesoon/assignments/AssignmentListScreen.kt`, `app/src/main/java/com/duesoon/ui/components/DueSoonComponents.kt` | Dùng biểu tượng xếp lớp giấy theo Azure Fanfold, thêm thẻ hạn gần nhất từ dữ liệu thật, kiểm tra lại `testDebugUnitTest assembleDebug`. |
| | | | | |
