# Cấu trúc code

## 1. Cây thư mục

```
DueSoon/
├── AGENTS.md, CLAUDE.md          Ngữ cảnh cho AI agent
├── README.md                     Cách chạy
├── AI_LOG.md                     Nhật ký dùng AI (bắt buộc)
├── docs/                         Tài liệu nhóm
├── .github/pull_request_template.md
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── gradle/libs.versions.toml     ★ mọi version thư viện
├── app/
│   ├── build.gradle.kts          BuildConfig.BASE_URL (debug: http://10.0.2.2:8000/)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   quyền, deep link duesoon://assignment, tắt WorkManager init mặc định
│       │   ├── res/                  strings.xml, themes.xml (cửa sổ), icon vector — KHÔNG có layout/
│       │   └── java/com/duesoon/     (xem mục 2)
│       ├── debug/AndroidManifest.xml cho phép HTTP thường khi gọi server local
│       └── test/java/com/duesoon/    unit test (JUnit4 + coroutines-test)
│           ├── testutil/MainDispatcherRule.kt
│           └── example/ExampleViewModelTest.kt
└── server/
    ├── requirements.txt, .env.example
    ├── seed.py               dữ liệu demo: 3 tài khoản, lớp MAD26A, 8 bài (chạy lại được)
    ├── scripts/              setup_host.ps1, update_server.ps1, run_server.ps1, install_task.ps1, common.ps1 (máy host, cổng 8765 + Cloudflare Tunnel, xem DEPLOY.md)
    ├── app/
    │   ├── main.py               FastAPI app, include routers, /health
    │   ├── database.py           engine, SessionLocal, get_db (DATABASE_URL từ env)
    │   ├── models.py             5 bảng + kiểu UTCDateTime (luôn UTC)
    │   ├── schemas.py            Pydantic (khớp DTO bên app)
    │   ├── security.py           bcrypt, JWT, get_current_user
    │   └── routers/              auth.py, assignments.py, courses.py
    └── tests/                    conftest.py (SQLite tạm), test_auth/assignments/courses/seed/time/health
```

## 2. Package Android (`com.duesoon`)

| Package | File hiện có | Sẽ thêm | Owner |
|---|---|---|---|
| *(gốc)* | `DueSoonApp.kt`, `MainActivity.kt` | — | Trí |
| `example` | `ExampleUiState.kt`, `ExampleViewModel.kt`, `ExampleScreen.kt` | — (mẫu để copy, không sửa) | Trí |
| `auth` | `LoginScreen.kt`, `RegisterScreen.kt` (placeholder) | `AuthViewModel`, `LoginUiState`, `SessionManager` | Toàn |
| `assignments` | `AssignmentListScreen.kt` (placeholder) | `ListViewModel`, `ListUiState`, `AssignmentCard`, `AssignmentFilters`, `SearchField`, `FilterRow`, `AssignmentDetailPane`, `AssignmentListDetail` | Khôi |
| `editor` | `EditorScreen.kt` (placeholder) | `EditorViewModel`, `EditorUiState`, `AssignmentValidator`, `DueDateField` | Đăng |
| `settings` | `SettingsScreen.kt` (placeholder) | `SettingsViewModel`, `SettingsRepository` | Đăng |
| `reminder` | `NotificationHelper.kt`, `ReminderWorker.kt` (khung) | `ReminderScheduler`, `DueSoonReminder` (`selectDueSoon`) | Đăng |
| `courses` | `CoursesScreen.kt`, `CourseDetailScreen.kt` (placeholder) | `CourseViewModel`, `CreateCourseDialog`, `JoinCourseDialog`, `MemberProgressList` | Bảo |
| `navigation` | `Routes.kt`, `AppNavHost.kt`, `DueSoonAppScaffold.kt`, `TopLevelDestination.kt` | deep link, start destination theo token | Bảo |
| `ui.theme` | `Color.kt`, `Type.kt`, `Theme.kt` | — | Bảo |
| `ui.components` | `PlaceholderContent.kt` (tạm, xoá dần) | `DueSoonTopBar`, `EmptyState`, `LoadingBox`, `ErrorState`, `ConfirmDialog` (Bảo); `OfflineBanner`, `UiMessage` (Toàn) | Bảo, Toàn |
| `data.model` | `Assignment.kt`, `Course.kt` (+ `CourseMember`) | — | Trí |
| `data.local` | `AssignmentEntity`, `CourseEntity`, `AssignmentDao`, `CourseDao`, `AppDatabase`, `Converters`, `SyncState` | — | Trí |
| `data.remote` | `ApiService`, `NetworkResult`, `SafeApiCall` (TODO), `dto/*` | `TokenStore`, `AuthInterceptor`, `ConnectivityObserver`, `FakeApiService` | Toàn |
| `data.repo` | `AssignmentRepository`, `CourseRepository`, `FakeAssignmentRepository`, `FakeCourseRepository` | `AssignmentRepositoryImpl`, `CourseRepositoryImpl` | Trí |
| `sync` | `SyncWorker.kt` (khung) | `SyncScheduler` | Trí |
| `di` | `DatabaseModule`, `RepositoryModule` (bind Fake), `NetworkModule` (rỗng) | — | Trí, Toàn |

## 3. Luồng dữ liệu

```
  ┌─────────── XxxScreen (stateless) ───────────┐
  │  vẽ từ state; người dùng bấm → gọi lambda    │
  └──────▲───────────────────────┬──────────────┘
         │ state                 │ onXxx()
  ┌──────┴──── XxxRoute ─────────▼──────────────┐
  │  hiltViewModel() + collectAsStateWithLifecycle│
  └──────▲───────────────────────┬──────────────┘
         │ StateFlow<UiState>    │
  ┌──────┴──── XxxViewModel ─────▼──────────────┐
  │  combine(repo flows, local state).stateIn() │
  └──────▲───────────────────────┬──────────────┘
         │ Flow<List<Assignment>>│ save / setCompleted / delete / refresh
  ┌──────┴──── Repository (interface) ──────────┐
  │  Fake (bây giờ)  │  Impl (từ tuần 3):        │
  │                  │   Room ◄── ghi PENDING    │
  │                  │   SyncWorker ──► API      │
  └─────────────────────────────────────────────┘
```

**Đồng bộ (SyncWorker):**
1. **Push**: `getPending()`. Bản PENDING gửi lên bằng `PUT /assignments/{id}`, bản DELETED bằng `DELETE`. Thành công thì đánh dấu SYNCED, thất bại thì giữ nguyên PENDING và `Result.retry()`.
2. **Pull**: `GET /assignments?since=lastSyncAt`. Ghi đè bản local đang **SYNCED** bằng bản server (kể cả `deleted = true` thì xoá local). Bản local đang **PENDING/DELETED** thì giữ nguyên: không so `updatedAt` ở đây, vì server trả giờ server còn local là giờ điện thoại. Lần push sau server tự quyết "bản mới hơn thắng" và trả lại bản đúng.
3. Lưu `lastSyncAt` vào DataStore: lấy `updated_at` **lớn nhất** trong kết quả pull (đây là giờ server), danh sách rỗng thì giữ nguyên. Xem `docs/API.md`, mục GET /assignments.
4. Nếu có bài mới của lớp thì gọi `NotificationHelper.showNewClassAssignment()`.

## 4. Điều hướng

`Routes.kt` (type-safe):

| Route | Tham số | Màn hình | Thanh điều hướng |
|---|---|---|---|
| `Login` | — | `LoginRoute` | ẩn |
| `Register` | — | `RegisterRoute` | ẩn |
| `AssignmentList` | — | `AssignmentListRoute` | hiện (tab Bài tập) |
| `Editor` | `assignmentId: String?`, `courseId: String?` | `EditorRoute` | ẩn |
| `Courses` | — | `CoursesRoute` | hiện (tab Lớp học) |
| `CourseDetail` | `courseId: String` | `CourseDetailRoute` | ẩn |
| `Settings` | — | `SettingsRoute` | hiện (tab Cài đặt) |

- `DueSoonAppScaffold` dùng `NavigationSuiteScaffold`: dọc thì hiện bottom bar, ngang/tablet thì hiện navigation rail.
- Đọc tham số trong ViewModel: `private val args = savedStateHandle.toRoute<Editor>()`.
- Deep link `duesoon://assignment/{id}` đã khai báo trong Manifest. Phần xử lý trong NavHost là TODO của Bảo + Khôi.

## 5. Thêm một màn hình mới (công thức)

1. Copy 3 file trong `example/` vào package của mình và đổi tên `Example` → `Xxx`.
2. Sửa `XxxUiState` cho đủ dữ liệu màn hình cần (luôn có `isLoading`, `message`).
3. `XxxViewModel` inject **interface** Repository, `combine` các flow rồi `stateIn`, mỗi hành động là một hàm `onXxx()`.
4. `XxxScreen` stateless: `Scaffold` + `SnackbarHost`, các trạng thái loading/empty/error, `@Preview` dọc + ngang.
5. Nếu là route mới: thêm vào `Routes.kt` và `composable<Xxx> { XxxRoute(...) }` trong `AppNavHost` (báo Bảo).
6. Viết unit test cho logic thuần và ViewModel (dùng `MainDispatcherRule` + Fake Repository).
7. Chạy `./gradlew testDebugUnitTest` và 2 lệnh kiểm tra "không XML", rồi mở PR.

## 6. Quy ước đặt tên

| Loại | Quy ước | Ví dụ |
|---|---|---|
| Route type-safe | Danh từ, `@Serializable` | `Editor(assignmentId)` |
| Composable cấp màn hình | `XxxRoute`, `XxxScreen` | `LoginRoute`, `LoginScreen` |
| State | `XxxUiState` | `ListUiState` |
| ViewModel | `XxxViewModel` | `EditorViewModel` |
| Hàm sự kiện | `onXxx` | `onQueryChange`, `onToggleDone` |
| Repository | interface `XxxRepository`; `FakeXxxRepository`; `XxxRepositoryImpl` | |
| DTO | hậu tố `Dto` / `Request` / `Response`, `@SerialName` cho snake_case | `AssignmentDto` |
| Test | `XxxTest`, tên hàm trong backtick mô tả hành vi | `` `search is case insensitive` `` |
