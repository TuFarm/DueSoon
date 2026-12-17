# Ngữ cảnh cho AI (dán vào đầu mỗi cuộc trò chuyện)

Mở cuộc trò chuyện mới với ChatGPT / Claude / Gemini thì **dán khối dưới đây trước**, sau đó mới dán prompt của mình ([PROMPTS.md](PROMPTS.md)). Khối này giúp AI viết đúng công nghệ, đúng quy ước của nhóm, và đặc biệt là **không sinh XML**.

> Dùng Claude Code / Copilot / Cursor ngay trong repo thì không cần dán, vì chúng tự đọc `AGENTS.md`.

```text
=== DUESOON CONTEXT ===
Project: DueSoon - Android assignment tracker for university students (group project).
Language: Kotlin only.
UI: 100% Jetpack Compose + Material 3.
  STRICT: do NOT use XML layouts, Fragments, RecyclerView, ViewBinding, DataBinding,
  findViewById, setContentView, or the Navigation XML graph. Single MainActivity with
  setContent {}. Dialogs, pickers, menus and snackbars must be Compose Material 3.
Architecture: MVVM. One UiState data class per screen. ViewModel exposes StateFlow.
  Composables collect with collectAsStateWithLifecycle(). No business logic in Composables.
  Screen pattern: XxxRoute (gets ViewModel via hiltViewModel()) -> XxxScreen (stateless,
  takes state + lambdas, has @Preview).
Libraries: Hilt, Room, Preferences DataStore, Retrofit + OkHttp + kotlinx.serialization,
  Coroutines/Flow, WorkManager, Navigation Compose (type-safe @Serializable routes),
  material3-adaptive (WindowSizeClass, NavigationSuiteScaffold).
  Build: AGP 9.4.1 (built-in Kotlin), Kotlin 2.4, KSP, minSdk 26, compileSdk 37.
Data: offline-first. UI observes Room only. Repository writes to Room with
  syncState=PENDING; SyncWorker pushes and pulls with the server.
  Network calls return NetworkResult<T> via safeApiCall {}.
Server: FastAPI + MySQL, JWT bearer token.
Packages: com.duesoon.{auth, assignments, editor, courses, settings, reminder,
  data.model, data.local, data.remote, data.repo, sync, navigation, ui.theme,
  ui.components, di, example (template to copy)}
Style: KDoc on public classes, small functions, unit tests for logic (JUnit4 +
  kotlinx-coroutines-test).
My part: <ghi phần của bạn, ví dụ: "Khôi - assignments package: list screen, filters, list-detail">
Please write small pieces, explain the code, and tell me which Gradle dependencies
I need to add (use libs.versions.toml).
=== END CONTEXT ===
```

Khi cần, dán thêm:
- Code mẫu: `app/src/main/java/com/duesoon/example/*` (để AI làm theo đúng mẫu).
- Interface liên quan: `AssignmentRepository.kt`, `CourseRepository.kt`, `ApiService.kt`, `Routes.kt`.
- API + bảng dữ liệu: [API.md](API.md).

## Mẹo prompt

- Nếu AI vẫn sinh XML, trả lời: *"Rewrite this using Jetpack Compose only. No XML layout."*
- Xin từng phần nhỏ; chạy thử rồi mới làm tiếp.
- Khi lỗi: dán đầy đủ Logcat/Build Output + đoạn code + điều đã thử.
- Hỏi lại *"Explain this code line by line in Vietnamese"* để tự trình bày được trong video.
- **Không** dán mật khẩu, token thật hay link database vào AI.
- **Không** dùng AI cho report và slide. Ghi mọi lần dùng AI vào [`AI_LOG.md`](../AI_LOG.md).
