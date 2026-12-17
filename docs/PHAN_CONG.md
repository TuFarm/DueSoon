# Phân công chi tiết

Nguồn: *DueSoon – Phân công công việc chi tiết (Phiên bản 2 – 100% Kotlin + Compose)*.
Lịch theo tuần xem [GIAI_DOAN.md](GIAI_DOAN.md). Prompt AI gợi ý xem [PROMPTS.md](PROMPTS.md).

## Tổng quan

| Thành viên | Vai trò | Phụ trách chính | Việc chung |
|---|---|---|---|
| **Tú** | Backend | Server FastAPI + MySQL, JWT, API lớp học, deploy, dữ liệu demo | Giữ tài liệu API |
| **Toàn** | Mạng + Đăng nhập | Retrofit, xử lý lỗi mạng, LoginScreen, RegisterScreen, OfflineBanner | — |
| **Trí** | Kiến trúc + Dữ liệu | Khung project, Hilt, Room, Repository, SyncWorker | Review kiến trúc + kiểm tra "không XML" |
| **Khôi** | Màn hình chính | Danh sách, tìm kiếm, lọc, sắp xếp, chi tiết, landscape | Tổng hợp slide |
| **Đăng** | Form + Nhắc nhở | Màn thêm/sửa, Settings, notification, ReminderWorker | — |
| **Bảo** | Giao diện chung + Lớp học | Theme, NavHost, NavigationSuiteScaffold, lớp học chung, README | Tổng hợp report + kiểm tra "không XML" |

> **Boilerplate đã làm sẵn những gì?** Khung project chạy được: Gradle, Hilt, Room, theme, điều hướng với màn hình tạm, mẫu `example`, interface Repository kèm bản Fake, `NetworkResult`, `ApiService`, DTO (bản nháp) và khung worker. Một số việc tuần 1–2 của Trí, Bảo, Toàn và Tú đã có **bản khởi đầu**. Người phụ trách cần đọc hiểu, chỉnh lại theo ý mình và giải thích được, không phải viết lại từ đầu. Trong code, mọi chỗ còn việc đều đánh dấu `TODO(<tên> – tuần N)`.
>
> Tìm việc của mình: `grep -rn "TODO(Khôi" app/src` (thay tên).

---

## 1. Tú – Backend (FastAPI + MySQL)

**Vai trò:** xây, deploy và giữ server ổn định; giữ tài liệu API cho cả nhóm.
**Thư mục:** `server/`, `docs/API.md`

**Boilerplate đã có:** `server/app/{main,database,models,schemas,security}.py`, 3 router trả về 501 cho đúng danh sách endpoint, `requirements.txt`, `.env.example`, `tests/test_health.py` (đang pass). `docs/API.md` là bản nháp lấy từ Phụ lục B.

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | Rà lại `docs/API.md` + JSON mẫu, gửi nhóm chốt. Kết nối MySQL local, kiểm tra 5 bảng (`models.py`). | `docs/API.md`, `database.py`, `models.py` |
| 2 | Đăng ký/đăng nhập (bcrypt + JWT), `get_current_user`; API bài tập: lấy theo `since`, upsert, xoá mềm, cập nhật trạng thái. Thử hết trên Swagger. | `security.py`, `schemas.py`, `routers/auth.py`, `routers/assignments.py` |
| 3 | API lớp học: tạo lớp (join code không trùng), tham gia bằng mã, danh sách lớp, thành viên + tiến độ. Chỉ owner đăng bài cho lớp. | `routers/courses.py` |
| 4 | Deploy Render/Railway + MySQL online; secret trong biến môi trường; dữ liệu demo (3 tài khoản, 1 lớp, 6–8 bài). Hỗ trợ Toàn, Trí tích hợp. | `seed.py`, `.env.example`, `render.yaml` |
| 5 | Viết pytest; sửa lỗi tích hợp; phần server trong README. | `tests/test_auth.py`, `tests/test_courses.py` |
| 6 | Kiểm tra server còn chạy trước khi quay video và trước hạn nộp. | — |

**Unit test bắt buộc:**
- Đăng nhập sai mật khẩu → 401.
- Tham gia lớp bằng mã sai → 404; tham gia lần hai → 409.
- Thành viên thường đăng bài cho lớp → 403.

**Cần học:** FastAPI (router, Pydantic, dependency, mã HTTP), SQLAlchemy ORM + MySQL, bcrypt, JWT. Ngoài ra cần đọc hiểu Kotlin/Compose cơ bản, vì Tú trình bày kiến trúc tổng thể trong video.
**Report:** thiết kế backend, sơ đồ CSDL, danh sách API, khó khăn khi deploy. **Video (~2,5'):** kiến trúc app + server, demo Swagger.

---

## 2. Toàn – Mạng và Đăng nhập

**Vai trò:** kết nối app với server, xử lý mọi lỗi mạng (quyết định điểm *Error Handling*), làm màn Login/Register.
**Package:** `data.remote`, `auth`, `ui.components` (OfflineBanner, ErrorSnackbar), `di.NetworkModule`

**Boilerplate đã có:** `NetworkResult` (đủ 5 trường hợp), `ApiService` (đủ endpoint), DTO trong `data/remote/dto/` (bản nháp theo API.md), chữ ký `safeApiCall` (thân hàm là `TODO`), `NetworkModule` rỗng, `LoginRoute`/`RegisterRoute` placeholder đã nối với NavHost. Trong `build.gradle.kts` đã có `BuildConfig.BASE_URL`.

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | Học Coroutines, Retrofit, DataStore. Đọc API.md, đối chiếu và sửa DTO. | `data/remote/dto/*.kt` |
| 2 | Cài đặt `safeApiCall`, `NetworkModule` (Hilt), `TokenStore` (DataStore), `AuthInterceptor`, `FakeApiService` cho Trí. | `SafeApiCall.kt`, `AuthInterceptor.kt`, `TokenStore.kt`, `di/NetworkModule.kt` |
| 3 | `LoginScreen`, `RegisterScreen` + `AuthViewModel`; `SessionManager` phát sự kiện đăng xuất khi gặp 401 để NavHost quay về Login. | `auth/*.kt`, `SessionManager.kt` |
| 4 | Chạy với server thật. `ConnectivityObserver` + `OfflineBanner`; quy ước lỗi chung qua Snackbar có "Thử lại". | `ConnectivityObserver.kt`, `ui/components/OfflineBanner.kt`, `UiMessage.kt` |
| 5 | Unit test; thử Login/Register khi xoay ngang; chụp ảnh lúc mất mạng. | `test/.../SafeApiCallTest.kt`, `AuthViewModelTest.kt` |

**Unit test bắt buộc:**
- `safeApiCall`: `IOException` → `NoInternet`; `SocketTimeoutException` → `Timeout`; HTTP 401 → `HttpError(401)`.
- `AuthViewModel`: email sai định dạng hoặc mật khẩu < 6 ký tự thì không gọi API, hiện lỗi.

**Lưu ý hợp đồng:** giữ nguyên chữ ký `LoginRoute(onLoggedIn, onRegisterClick)` và `RegisterRoute(onRegistered, onBack)`.
**Report:** cách app giao tiếp với server, xử lý lỗi mạng. **Video (~2'):** đăng nhập, tắt Wi-Fi thấy banner + nút thử lại.

---

## 3. Trí – Kiến trúc, Room và Đồng bộ

**Vai trò:** giữ khung project và kiến trúc MVVM, làm tầng dữ liệu offline-first (điểm *Architecture*, *Data Persistence*).
**Package:** khung project, `data.local`, `data.repo`, `sync`, `di.DatabaseModule`, `di.RepositoryModule`

**Boilerplate đã có:** toàn bộ việc tuần 1: `libs.versions.toml`, `DueSoonApp` (Hilt + HiltWorkerFactory), `MainActivity`, các package, mẫu `example/*` kèm test mẫu. Phần lớn việc tuần 2 cũng đã có: `AssignmentEntity`, `CourseEntity`, DAO, `AppDatabase`, `DatabaseModule`, interface `AssignmentRepository`/`CourseRepository`, `FakeAssignmentRepository`/`FakeCourseRepository`, `RepositoryModule` (đang bind Fake). Ngoài ra có khung `SyncWorker` (@HiltWorker).

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | **Đọc hiểu và chịu trách nhiệm** khung có sẵn (giải thích được từng file). Tạo repo GitHub cùng Bảo, push. Hướng dẫn nhóm dùng mẫu `example`. | `DueSoonApp.kt`, `MainActivity.kt`, `libs.versions.toml`, `example/*` |
| 2 | Rà entity/DAO theo Phụ lục A, bổ sung nếu thiếu; viết `FakeAssignmentDao` cho test. Đảm bảo Khôi, Đăng, Bảo chạy được với Fake. | `data/local/*`, `data/repo/Fake*` |
| 3 | Repository thật (offline-first), `SyncWorker` + `SyncScheduler` (khi có thay đổi + định kỳ 15', chỉ khi có mạng), xung đột theo `updatedAt`, lưu `lastSyncAt`. Đổi binding trong `RepositoryModule`. | `AssignmentRepositoryImpl.kt`, `CourseRepositoryImpl.kt`, `SyncWorker.kt`, `SyncScheduler.kt` |
| 4 | Chạy với API thật; phát hiện bài mới của lớp → gọi `NotificationHelper.showNewClassAssignment()`; cung cấp `syncStatus: StateFlow` cho UI. | `SyncWorker.kt` |
| 5 | Unit test Repository; review PR (kiến trúc + không XML); vẽ sơ đồ kiến trúc cho report. | `test/.../AssignmentRepositoryTest.kt` |

**Unit test bắt buộc:**
- Bản PENDING được đẩy lên server và chuyển thành SYNCED.
- Bản server có `updatedAt` mới hơn ghi đè bản local cũ hơn.
- Đẩy lên thất bại thì bản ghi vẫn PENDING.

**Report:** MVVM, sơ đồ luồng dữ liệu, offline-first và đồng bộ. **Video (~2,5'):** giải thích cấu trúc theo package; thêm bài khi offline rồi bật mạng để đồng bộ.

---

## 4. Khôi – Màn hình danh sách và giao diện landscape

**Vai trò:** màn hình chính, nơi người dùng ở lâu nhất (điểm *Responsiveness*, một phần *User Interactivity*).
**Package:** `assignments` (ListRoute, ListScreen, DetailPane, ListViewModel, AssignmentFilters)

**Boilerplate đã có:** `AssignmentListRoute(onAddClick, onEditClick)` (placeholder), `FakeAssignmentRepository` có sẵn dữ liệu mẫu cho đủ trường hợp (quá hạn, < 24h, đã xong, bài của lớp). Thư viện `material3-adaptive` (ListDetailPaneScaffold) đã được thêm vào project.

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | Học Compose: state, recomposition, state hoisting, LazyColumn, @Preview (codelab Android Basics with Compose Unit 1–3). Đọc mẫu `example`. | — |
| 2 | `AssignmentCard`; `AssignmentListScreen` dùng FakeRepository; `ListUiState`; hàm thuần `filterAssignments` + test. | `AssignmentCard.kt`, `AssignmentListScreen.kt`, `ListViewModel.kt`, `AssignmentFilters.kt` |
| 3 | Ô tìm kiếm, FilterChip (môn, trạng thái), menu sắp xếp, checkbox hoàn thành, số bài còn lại, loading/empty/error, `PullToRefreshBox` gọi `repository.refresh()`. | `SearchField.kt`, `FilterRow.kt` |
| 4 | Responsive: `ListDetailPaneScaffold`. Dọc: bấm thẻ mở chi tiết; ngang/tablet: danh sách trái, chi tiết phải. Giữ bài đang chọn khi xoay. | `AssignmentDetailPane.kt`, `AssignmentListDetail.kt` |
| 5 | Chụp ảnh dọc/ngang; ghép slide 6 người. | `test/.../AssignmentFiltersTest.kt` |

**Unit test bắt buộc:**
- Lọc "Chưa xong" chỉ trả về bài chưa hoàn thành.
- Tìm kiếm không phân biệt hoa/thường.
- Kết quả sắp theo hạn nộp tăng dần.

**Lưu ý hợp đồng:** giữ chữ ký `AssignmentListRoute(onAddClick, onEditClick)`. Từ màn chi tiết, nút "Sửa" gọi `onEditClick(id)`.
**Report:** thiết kế màn chính, hỗ trợ dọc/ngang. **Video (~2'):** tìm kiếm, lọc, đánh dấu xong, xoay ngang.

---

## 5. Đăng – Form, Cài đặt và Thông báo

**Vai trò:** form nhập liệu, kiểm tra input, notification (nhiều điểm *User Interactivity*).
**Package:** `editor`, `settings`, `reminder`

**Boilerplate đã có:** route `Editor(assignmentId?, courseId?)`, placeholder `EditorRoute(onDone)` và `SettingsRoute(onLoggedOut)`, khung `NotificationHelper` (chữ ký 3 hàm + hằng số channel + deep link) và `ReminderWorker` (@HiltWorker). Manifest đã khai báo `POST_NOTIFICATIONS` và deep link `duesoon://assignment`.

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | Học TextField, DatePicker/TimePicker Material 3, WorkManager, notification. | — |
| 2 | `EditorScreen`: tiêu đề, môn (ExposedDropdownMenuBox), hạn nộp (DatePickerDialog + TimePicker), ghi chú; `EditorUiState`; `AssignmentValidator` + test. | `EditorScreen.kt`, `EditorViewModel.kt`, `AssignmentValidator.kt`, `DueDateField.kt` |
| 3 | Lưu qua Repository; chế độ sửa (`savedStateHandle.toRoute<Editor>()`); nhận `courseId` cho Bảo; lưu lỗi thì giữ dữ liệu. `SettingsScreen`: Switch nhắc, giờ nhắc, đăng xuất. **Bàn giao `showNewClassAssignment()` cho Trí.** | `EditorViewModel.kt`, `SettingsScreen.kt`, `SettingsViewModel.kt`, `SettingsRepository.kt` |
| 4 | `NotificationHelper` (channel, nhắc hạn, bài mới của lớp); `ReminderWorker` chạy mỗi ngày đúng giờ; xin quyền bằng `rememberLauncherForActivityResult`; bấm notification mở đúng bài. | `NotificationHelper.kt`, `ReminderWorker.kt`, `ReminderScheduler.kt`, `DueSoonReminder.kt` |
| 5 | Thử trên máy ảo Android 13+; chụp notification và form báo lỗi. | `test/.../AssignmentValidatorTest.kt`, `DueSoonSelectorTest.kt` |

**Unit test bắt buộc:**
- Tiêu đề trống (hoặc toàn khoảng trắng) bị báo lỗi.
- Chưa chọn hạn nộp bị báo lỗi.
- `selectDueSoon` lấy bài chưa xong có hạn trong 24h tới, bỏ bài đã xong cùng hạn.

**Lưu ý hợp đồng:** không đổi tên/tham số `NotificationHelper.showNewClassAssignment(assignment)` khi chưa báo Trí. Múi giờ dùng `Asia/Ho_Chi_Minh`.
**Report:** form + kiểm tra lỗi, cơ chế nhắc nhở. **Video (~2'):** thêm bài với lỗi input, bật nhắc, notification mở đúng bài.

---

## 6. Bảo – Giao diện chung, Điều hướng và Lớp học chung

**Vai trò:** theme, điều hướng, component dùng chung, tính năng lớp học chung (điểm sáng tạo); quản lý GitHub, tổng hợp report.
**Package:** `ui.theme`, `ui.components`, `navigation`, `courses`

**Boilerplate đã có:** `Color.kt`/`Type.kt`/`Theme.kt` (seed `#1F4E79`, light + dark, dynamic color tuỳ chọn), `Routes.kt` (7 route @Serializable), `AppNavHost` nối đủ màn hình placeholder, `DueSoonAppScaffold` (NavigationSuiteScaffold: bottom bar ↔ rail), icon tạm, `PlaceholderContent`. `FakeCourseRepository` giả lập lỗi: mã `DSA123` tham gia được, `SE2026` trả 409, mã khác trả 404.

| Tuần | Việc cần làm | File |
|---|---|---|
| 1 | Tạo repo GitHub public, bảo vệ nhánh `main`. Chỉnh màu (Material Theme Builder), font, icon app thật. Kiểm tra điều hướng dọc/ngang. | `ui/theme/*`, `res/drawable/ic_launcher_*.xml`, `navigation/*` |
| 2 | Component dùng chung: `DueSoonTopBar`, `EmptyState`, `LoadingBox`, `ErrorState`, `ConfirmDialog` (KDoc + Preview sáng/tối). Gửi nhóm cách dùng; xoá dần `PlaceholderContent`. | `ui/components/*.kt` |
| 3 | `CoursesScreen`, `CreateCourseDialog` (sao chép bằng clipboard, chia sẻ bằng `ACTION_SEND`), `JoinCourseDialog`, `CourseViewModel`. Cùng Toàn: start destination theo token + xử lý 401. | `CoursesScreen.kt`, `CreateCourseDialog.kt`, `JoinCourseDialog.kt`, `CourseViewModel.kt` |
| 4 | `CourseDetailScreen`: tab bài tập + tab thành viên (owner) với tiến độ; owner có FAB → `Editor(courseId)`. Cùng Khôi: deep link mở đúng bài. | `CourseDetailScreen.kt`, `MemberProgressList.kt` |
| 5 | README (ảnh, cách chạy, tài khoản demo); GitHub Actions chạy `./gradlew testDebugUnitTest`; ghép report, kiểm tra Turnitin < 25%. | `README.md`, `.github/workflows/test.yml` |

**Unit test bắt buộc:**
- Join code hợp lệ: đúng 6 ký tự chữ/số, tự in hoa, bỏ khoảng trắng.
- `CourseViewModel`: mã sai (404) và đã tham gia (409) hiện đúng thông báo.

**Report:** lớp học chung, thiết kế giao diện, điều hướng; ghép toàn bộ report. **Video (~2'):** tạo lớp trên máy A, tham gia trên máy B, đăng bài và máy B nhận thông báo.
