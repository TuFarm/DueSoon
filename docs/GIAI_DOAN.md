# Các giai đoạn phát triển

Dự án chạy 6 tuần, chia thành 6 giai đoạn. Mỗi giai đoạn có mục tiêu chung, việc của từng người, mốc bàn giao và điều kiện "xong". Việc chi tiết theo file xem [PHAN_CONG.md](PHAN_CONG.md).

> **Quy tắc ưu tiên:** mốc bàn giao (mục *Bàn giao*) quan trọng hơn việc riêng. Trễ một mốc là người khác phải chờ.

## Tổng quan lộ trình

| Giai đoạn | Tuần | Mục tiêu của cả nhóm |
|---|---|---|
| 1. Nền tảng | 1 | Học Compose; chốt API; nắm khung project, theme, điều hướng (boilerplate) |
| 2. Làm với dữ liệu giả | 2 | Mỗi người làm phần mình với Fake Repository / Fake API, không chờ server |
| 3. Hoàn thiện tính năng | 3 | Đăng nhập, đồng bộ, nhắc nhở, lớp học chung |
| 4. Tích hợp | 4 | Chạy với server thật; landscape; xử lý lỗi; mỗi người có unit test |
| 5. Ổn định + tài liệu | 5 | Sửa lỗi, thử trên 2 máy, chụp màn hình, viết report và slide phần mình |
| 6. Nộp bài | 6 | Ghép report + slide, quay video 15' (đủ 6 người), nhóm trưởng nộp |

## Mốc bàn giao (ai cần gì từ ai)

| Cuối tuần | Người giao | Bàn giao | Người nhận | Trạng thái |
|---|---|---|---|---|
| 1 | Tú | `docs/API.md`: endpoint + JSON mẫu (chốt) | Toàn, Trí | Bản nháp đã có, Tú chốt |
| 1 | Trí | Project Compose chạy được, Hilt, đủ package, mẫu `example` | Cả nhóm | ✅ Có trong boilerplate |
| 1 | Bảo | `DueSoonTheme`, `AppNavHost` + màn trống, component chung | Khôi, Đăng, Toàn | ✅ Theme + NavHost có sẵn; component chung làm ở tuần 2 |
| 2 | Trí | Interface `AssignmentRepository`, `CourseRepository` + bản Fake có dữ liệu mẫu | Khôi, Đăng, Bảo | ✅ Có trong boilerplate |
| 2 | Toàn | `ApiService`, `NetworkResult`, `safeApiCall`, `FakeApiService` | Trí | `ApiService` + `NetworkResult` có sẵn; còn `safeApiCall`, `FakeApiService` |
| 3 | Đăng | `EditorScreen` nhận tham số `courseId` | Bảo | Route `Editor(courseId)` có sẵn |
| 3 | Đăng | `NotificationHelper.showNewClassAssignment()` | Trí | Chữ ký có sẵn, thân hàm là TODO |
| 4 | Tú | Server chạy public + tài khoản demo | Cả nhóm | — |

---

## Giai đoạn 1 – Nền tảng (tuần 1)

**Mục tiêu:** cả nhóm build được project, hiểu mẫu Route → Screen, API được chốt.

| Người | Việc |
|---|---|
| Tú | Chốt `docs/API.md`; chạy server local với MySQL; kiểm tra 5 bảng |
| Toàn | Học Coroutines/Retrofit/DataStore; đối chiếu DTO với API.md |
| Trí | Đọc hiểu boilerplate, giải thích cho nhóm; push repo; hướng dẫn mẫu `example` |
| Khôi | Codelab Compose Unit 1–3; đọc mẫu `example` |
| Đăng | Học TextField, DatePicker/TimePicker, WorkManager, notification |
| Bảo | Repo GitHub + bảo vệ `main`; chỉnh màu, font, icon; kiểm tra điều hướng dọc/ngang |

**Xong khi:** mọi người clone, mở Android Studio, chạy được app trên máy ảo; `./gradlew testDebugUnitTest` pass; API.md được cả nhóm đồng ý.

## Giai đoạn 2 – Làm với dữ liệu giả (tuần 2)

**Mục tiêu:** mỗi màn hình có giao diện thật chạy trên `Fake*Repository`.

| Người | Việc |
|---|---|
| Tú | Auth (bcrypt + JWT) + API bài tập; thử trên Swagger |
| Toàn | `safeApiCall`, `NetworkModule`, `TokenStore`, `AuthInterceptor`, `FakeApiService` |
| Trí | Hoàn thiện Room theo Phụ lục A; `FakeAssignmentDao` cho test |
| Khôi | `AssignmentCard`, `AssignmentListScreen`, `ListViewModel`, `filterAssignments` + test |
| Đăng | `EditorScreen`, `EditorViewModel`, `AssignmentValidator` + test |
| Bảo | Component dùng chung (TopBar, EmptyState, LoadingBox, ErrorState, ConfirmDialog) |

**Xong khi:** màn danh sách và form chạy với dữ liệu giả; mỗi người có ít nhất 1 unit test cho logic của mình.

## Giai đoạn 3 – Hoàn thiện tính năng (tuần 3)

**Mục tiêu:** đủ tính năng chính, vẫn có thể chạy với Fake khi server chưa xong.

| Người | Việc |
|---|---|
| Tú | API lớp học + kiểm tra quyền owner |
| Toàn | Login/Register + `AuthViewModel`; `SessionManager` xử lý 401 |
| Trí | `AssignmentRepositoryImpl`, `CourseRepositoryImpl`, `SyncWorker`, `SyncScheduler`; đổi binding |
| Khôi | Tìm kiếm, FilterChip, sắp xếp, PullToRefresh, các trạng thái loading/empty/error |
| Đăng | Lưu/sửa bài, `courseId`; `SettingsScreen`; bàn giao `showNewClassAssignment()` |
| Bảo | `CoursesScreen`, tạo/tham gia lớp; start destination theo token (cùng Toàn) |

**Xong khi:** luồng đăng nhập → thêm bài → đánh dấu xong → tạo/tham gia lớp chạy trọn vẹn.

## Giai đoạn 4 – Tích hợp với server thật (tuần 4)

**Mục tiêu:** app nói chuyện với server đã deploy; giao diện thích ứng; lỗi được xử lý.

| Người | Việc |
|---|---|
| Tú | Deploy Render/Railway + MySQL online; seed dữ liệu demo; hỗ trợ tích hợp |
| Toàn | Chạy với server thật; `ConnectivityObserver` + `OfflineBanner`; Snackbar "Thử lại" |
| Trí | Đồng bộ với API thật; báo bài mới của lớp; `syncStatus` cho UI |
| Khôi | `ListDetailPaneScaffold` cho landscape/tablet; giữ bài đang chọn khi xoay |
| Đăng | Notification + `ReminderWorker` + xin quyền + deep link |
| Bảo | `CourseDetailScreen` (tab bài tập + thành viên); deep link (cùng Khôi) |

**Xong khi:** demo được trên 2 máy (tạo lớp ở máy A, máy B nhận bài); tắt mạng vẫn dùng được; mỗi người có đủ unit test bắt buộc.

## Giai đoạn 5 – Ổn định và tài liệu (tuần 5)

- Sửa lỗi tích hợp; thử trên 2 máy và Android 13+.
- Unit test còn thiếu; GitHub Actions (Bảo) chạy test trên mỗi PR.
- Mỗi người chụp ảnh màn hình (dọc + ngang), **tự viết** phần report và slide của mình (không dùng AI).
- README hoàn chỉnh (Bảo), phần server (Tú).

**Xong khi:** không còn `TODO(` trong code (`grep -rn "TODO(" app/src server/app`), CI xanh, mỗi người nộp phần report và slide cho Bảo và Khôi.

## Giai đoạn 6 – Nộp bài (tuần 6)

- Bảo ghép report (mẫu Pre-thesis, Turnitin < 25%, Appendix = `AI_LOG.md`); Khôi ghép slide.
- Quay video 15 phút, đủ 6 người, mỗi người ~2–2,5 phút cho phần mình.
- Tú kiểm tra server còn chạy trước khi quay và trước hạn nộp.
- Nhóm trưởng nộp bài.
