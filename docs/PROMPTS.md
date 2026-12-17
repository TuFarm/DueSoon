# Prompt AI gợi ý cho từng thành viên

> Trích nguyên văn từ tài liệu phân công. Dòng `<CONTEXT>` = dán khối trong [AI_CONTEXT.md](AI_CONTEXT.md).
> Phụ lục A/B (bảng dữ liệu, API) nằm trong [API.md](API.md). Nhớ ghi lại mỗi lần dùng vào `AI_LOG.md`.
> Một số việc đã có sẵn trong boilerplate (xem [PHAN_CONG.md](PHAN_CONG.md)): khi dùng prompt cho phần đó, hãy dán code hiện có và yêu cầu AI **chỉnh sửa / giải thích** thay vì viết lại từ đầu.

## 1. Tú – Backend (FastAPI + MySQL)

### Prompt 1 – Khung project

```text
I am building the backend for an Android app called DueSoon.
Stack: Python 3.11, FastAPI, SQLAlchemy 2.0, PyMySQL, MySQL, Pydantic v2.
Database design: <dán Phụ lục A – bảng MySQL>
Create the project structure, database.py (read DATABASE_URL from env),
SQLAlchemy models for the 5 tables and requirements.txt.
Do not write routers yet. Explain each file in 1-2 sentences.
```

### Prompt 2 – Đăng nhập bằng JWT

```text
Add authentication: POST /auth/register, POST /auth/login, GET /me.
Hash passwords with passlib bcrypt. Create JWT with python-jose, 7-day expiry,
secret from env JWT_SECRET. Write a get_current_user dependency.
Return {"detail": "..."} with correct status codes (400, 401, 409).
Explain how the token flows from login to a protected endpoint.
```

### Prompt 3 – API đồng bộ bài tập

```text
Write routers/assignments.py: <dán các dòng assignments trong Phụ lục B>
Rules: GET ?since returns personal assignments and assignments of all courses
the user joined, with updated_at > since, including soft-deleted ones.
PUT is an upsert using the client UUID. Only the course owner can create or
edit an assignment that has course_id (else 403). Each item includes the
current user's completed status from assignment_status.
```

### Prompt 4 – Lớp học chung

```text
Write routers/courses.py: POST /courses, POST /courses/join, GET /courses,
GET /courses/{id}/members. Join code: 6 uppercase letters/digits, unique,
retry if collision. Wrong code -> 404, already a member -> 409.
Members endpoint is owner-only and returns each member with the number of
completed assignments in that course.
```

### Prompt 5 – Deploy và kiểm tra bảo mật

```text
Guide me step by step to deploy this FastAPI app to Render with a managed
MySQL database. Secrets must be environment variables, never in Git.
Then review my code for security problems (missing permission checks,
SQL injection, leaking password_hash). List problems first, then fix them.
<dán code>
```

## 2. Toàn – Mạng và Đăng nhập

### Prompt 1 – Lớp mạng

```text
<CONTEXT>
Create the network layer for this API: <dán API.md>
Include: ApiService (Retrofit, suspend functions), DTOs with @Serializable,
TokenStore using Preferences DataStore (token: Flow<String?>, save, clear),
AuthInterceptor adding "Authorization: Bearer <token>", and a Hilt
NetworkModule with 15s timeouts and HttpLoggingInterceptor in debug only.
```

### Prompt 2 – Xử lý lỗi mạng

```text
<CONTEXT>
Write sealed interface NetworkResult<out T> { Success, HttpError(code, message),
NoInternet, Timeout, Unknown } and suspend fun <T> safeApiCall(block): NetworkResult<T>.
Parse {"detail": "..."} from error bodies. Add a function that maps each case
to a short user message. Then write JUnit tests for all cases.
```

### Prompt 3 – Màn hình đăng nhập (Compose)

```text
<CONTEXT>
Create LoginRoute, LoginScreen and AuthViewModel. UiState: email, password,
passwordVisible, isLoading, emailError, passwordError, message.
Use OutlinedTextField with isError + supportingText, a show/hide password icon,
a Button with a CircularProgressIndicator while loading, and a SnackbarHost.
Validate before calling the API. Column must use verticalScroll so it works
in landscape. Add @Preview for portrait and landscape (widthDp = 800).
No XML.
```

### Prompt 4 – Đăng xuất tự động khi token hết hạn

```text
<CONTEXT>
When any request returns 401, I want to clear the token and send the user
back to the Login screen. Design a SessionManager (Hilt singleton) with a
SharedFlow<SessionEvent>. Show how AuthInterceptor triggers it and how the
Compose NavHost collects it with LaunchedEffect and navigates to Login with
popUpTo(0). Explain why we do not navigate directly from the interceptor.
```

### Prompt 5 – Banner mất mạng

```text
<CONTEXT>
Write ConnectivityObserver that exposes Flow<Boolean> using
ConnectivityManager.NetworkCallback with callbackFlow, and an OfflineBanner
composable using AnimatedVisibility at the top of the Scaffold content.
Show how a screen uses it together with a Snackbar that has a "Retry" action.
```

## 3. Trí – Kiến trúc, Room và Đồng bộ

### Prompt 1 – Khung project Compose

```text
<CONTEXT>
I created a new project from the "Empty Activity" (Compose) template.
Help me set up: libs.versions.toml with Compose BOM, Material 3,
material3-adaptive, Navigation Compose, kotlinx.serialization, Hilt (KSP),
Room (KSP), DataStore, WorkManager + hilt-work, Retrofit, OkHttp, JUnit,
coroutines-test. Then DueSoonApp (@HiltAndroidApp) and MainActivity
(@AndroidEntryPoint, enableEdgeToEdge, setContent only). No XML layouts.
```

### Prompt 2 – File mẫu cho cả nhóm

```text
<CONTEXT>
Write a template that all teammates will copy for every screen:
ExampleUiState (data class), ExampleViewModel (@HiltViewModel, StateFlow,
onEvent functions), ExampleRoute (hiltViewModel + collectAsStateWithLifecycle)
and ExampleScreen (stateless, Scaffold + SnackbarHost, @Preview).
Add comments explaining each rule so beginners can follow it.
```

### Prompt 3 – Room

```text
<CONTEXT>
Create Room entities, DAOs, AppDatabase and a Hilt DatabaseModule:
<dán Phụ lục A – bảng Room>
AssignmentDao: observeAll(): Flow<List<AssignmentEntity>>, observeById(id),
getPending(), upsert(item), upsertAll(list), markSynced(ids).
Add TypeConverters for Instant and the SyncState enum.
```

### Prompt 4 – Repository offline-first + đồng bộ

```text
<CONTEXT>
Using the DAO above and this ApiService <dán>, write AssignmentRepositoryImpl
and SyncWorker (@HiltWorker). Rules: UI only observes Room; save() writes
to Room with syncState=PENDING and updatedAt=now, then enqueues unique
one-time sync work with a CONNECTED constraint; SyncWorker pushes pending
items, then pulls with ?since=lastSyncAt stored in DataStore; newer
updatedAt wins. First explain the algorithm step by step, then the code.
```

### Prompt 5 – Test Repository

```text
<CONTEXT>
Write JUnit tests with kotlinx-coroutines-test for AssignmentRepositoryImpl
using FakeAssignmentDao and FakeApiService (in-memory). Cases: pending items
are pushed and marked SYNCED; newer server item overwrites older local item;
a failed push keeps the item PENDING.
```

## 4. Khôi – Màn hình danh sách và giao diện landscape

### Prompt 1 – Logic lọc (viết trước, dễ test)

```text
<CONTEXT>
Write a pure Kotlin function:
fun filterAssignments(list: List<Assignment>, query: String, courseId: String?,
  status: StatusFilter): List<Assignment>
StatusFilter = ALL, INCOMPLETE, COMPLETED. Case-insensitive search on title.
Sort by dueAt ascending. Then write 4 JUnit tests.
```

### Prompt 2 – Thẻ bài tập

```text
<CONTEXT>
Create a stateless composable AssignmentCard(assignment, onToggleDone, onClick).
Show title, course name, due date ("Due in 2 days", "Overdue"), and a Checkbox.
Colour the due text with MaterialTheme.colorScheme.error if overdue and
tertiary if due within 24h. Completed items show the title with line-through.
Add @Preview for normal, due soon, overdue and completed states.
```

### Prompt 3 – Màn hình danh sách

```text
<CONTEXT>
Create AssignmentListRoute, AssignmentListScreen and ListViewModel.
ListViewModel combines repository.observeAssignments(), query, courseFilter
and statusFilter into StateFlow<ListUiState> using filterAssignments().
Screen: TopAppBar with "N assignments left", search field, a horizontally
scrollable row of FilterChips, LazyColumn of AssignmentCard with keys,
PullToRefreshBox, FloatingActionButton to add, empty/loading/error states.
```

### Prompt 4 – Landscape / list-detail

```text
<CONTEXT>
Make the assignment list adaptive using ListDetailPaneScaffold from
material3-adaptive. Compact width: list only, tap opens detail, back returns.
Medium/Expanded width (landscape phone, tablet): list and detail side by side.
Keep the selected assignment after rotation. Show an empty detail pane
("Select an assignment") when nothing is selected.
```

### Prompt 5 – Kiểm tra lại

```text
<CONTEXT>
Review my composables for: unnecessary recomposition, state that should be
hoisted, missing keys in LazyColumn, hard-coded colours instead of
MaterialTheme, and anything that breaks in landscape. <dán code>
```

## 5. Đăng – Form, Cài đặt và Thông báo

### Prompt 1 – Kiểm tra dữ liệu nhập

```text
<CONTEXT>
Write AssignmentValidator with fun validate(title: String, dueAt: Instant?,
now: Instant): ValidationResult that returns field errors: blank title,
title longer than 100 chars, missing due date, and a warning (not an error)
when the due date is in the past. Then write JUnit tests.
```

### Prompt 2 – Form thêm/sửa (Compose)

```text
<CONTEXT>
Create EditorRoute, EditorScreen and EditorViewModel. Route args:
assignmentId: String? (edit mode) and courseId: String? (class assignment).
Fields: title (OutlinedTextField), course (ExposedDropdownMenuBox),
due date + time (read-only field that opens Material 3 DatePickerDialog then
a TimePicker dialog), note (multi-line). Show errors with supportingText.
If save fails, keep the input and show a Snackbar with Retry.
Portrait: one column. Landscape: two columns. Whole form scrollable. No XML.
```

### Prompt 3 – Màn hình Cài đặt

```text
<CONTEXT>
Create SettingsScreen and SettingsViewModel backed by a SettingsRepository
using Preferences DataStore: remindersEnabled (Boolean), reminderTime
(hour, minute). UI: ListItem with Switch, ListItem that opens a TimePicker
dialog, and a "Log out" button with a confirmation AlertDialog.
When settings change, reschedule the reminder work.
```

### Prompt 4 – Nhắc nhở hằng ngày

```text
<CONTEXT>
Write a pure function selectDueSoon(items, now: Instant, zone: ZoneId) that
returns incomplete assignments due within the next 24 hours, with JUnit tests
(include a completed assignment with the same deadline - must be excluded).
Then write ReminderWorker (@HiltWorker) and ReminderScheduler that runs it
daily at the user's reminder time, and NotificationHelper with a channel and
a PendingIntent deep link duesoon://assignment/{id}.
```

### Prompt 5 – Quyền thông báo trong Compose

```text
<CONTEXT>
Show how to request POST_NOTIFICATIONS on Android 13+ inside a composable
using rememberLauncherForActivityResult. Ask when the user turns reminders
on. If denied, turn the switch off and show a Snackbar with an action that
opens the app notification settings. Also show how to test the worker
immediately without waiting one day.
```

## 6. Bảo – Giao diện chung, Điều hướng và Lớp học chung

### Prompt 1 – Theme Material 3

```text
<CONTEXT>
Create Color.kt, Type.kt and Theme.kt (DueSoonTheme) for Material 3 in
Compose. Seed colour: <mã màu nhóm chọn, ví dụ #1F4E79>. Light and dark
colour schemes, dynamic colour on Android 12+ (optional flag).
Check text/background contrast. No colours defined in XML.
```

### Prompt 2 – Điều hướng

```text
<CONTEXT>
Create type-safe routes with @Serializable: Login, Register, AssignmentList,
Editor(assignmentId: String? = null, courseId: String? = null), Courses,
CourseDetail(courseId: String), Settings. Build AppNavHost and a
DueSoonAppScaffold using NavigationSuiteScaffold with 3 top-level
destinations (Assignments, Classes, Settings) that shows a bottom bar in
portrait and a navigation rail in landscape. Start at Login if no token.
Add deep link duesoon://assignment/{id}. Use placeholder screens for now.
```

### Prompt 3 – Component dùng chung

```text
<CONTEXT>
Create reusable composables: DueSoonTopBar(title, onBack?, actions),
EmptyState(icon, title, message, actionLabel?, onAction?), LoadingBox(),
ErrorState(message, onRetry), ConfirmDialog(title, text, onConfirm, onDismiss).
Each with KDoc and @Preview in light and dark theme.
```

### Prompt 4 – Lớp học chung

```text
<CONTEXT>
Create CoursesRoute, CoursesScreen, CourseViewModel using CourseRepository
<dán interface>. Features: list joined classes (owner badge), FAB menu with
"Create class" and "Join class". CreateCourseDialog shows the join code with
Copy (LocalClipboardManager) and Share (ACTION_SEND Intent from LocalContext).
JoinCourseDialog validates the code (6 letters/digits, auto uppercase).
Handle 404 and 409 with clear Snackbar messages.
```

### Prompt 5 – Chi tiết lớp và GitHub Actions

```text
<CONTEXT>
Create CourseDetailScreen with two tabs (PrimaryTabRow): "Assignments" and
"Members" (owner only, shows each member and completed/total with a
LinearProgressIndicator). Owner sees a FAB that navigates to
Editor(courseId = id). Then write a GitHub Actions workflow that runs
./gradlew testDebugUnitTest on every pull request.
```
