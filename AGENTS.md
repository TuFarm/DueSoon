# AGENTS.md – DueSoon

Context for AI coding assistants (Claude Code, Copilot, Cursor, Gemini, Codex...).
Read this whole file before writing code. Vietnamese team docs live in `docs/`.

## 1. What this project is

**DueSoon** is an Android app that helps university students track assignment deadlines.
It is a 6-person group project for the course **IT133IU – Mobile Application Development (2026)**.

Core features:
- Personal assignments: add / edit / delete, mark done, search, filter, sort by due date.
- Offline-first: everything works without internet; changes sync to the server later.
- Daily reminder notifications for assignments due within 24h.
- **Shared classes** (the team's "creativity" feature): a class owner creates a class, gets a
  6-character join code, classmates join with it; assignments the owner posts appear on every
  member's phone (with a notification), and the owner sees each member's progress.
- Adaptive UI: portrait and landscape / tablet (list-detail, navigation rail).

Two codebases in this repo:
| Folder | What | Stack |
|---|---|---|
| `app/` | Android app | Kotlin, Jetpack Compose, Material 3 |
| `server/` | REST API | Python 3.11+, FastAPI, SQLAlchemy 2, MySQL, JWT |

## 2. HARD CONSTRAINTS (violations cost marks – never break them)

1. **Kotlin + Jetpack Compose only for UI. No XML layouts.** Never create or suggest:
   files in `res/layout/`, `setContentView`, `findViewById`, Fragments, multiple Activities,
   RecyclerView/Adapter, ViewBinding, DataBinding, navigation XML graphs, `res/menu`,
   View-based dialogs/pickers, Toast for errors, or colours/styles defined in XML.
   Use instead: `@Composable` functions, single `MainActivity` + `setContent {}`, Navigation
   Compose with `@Serializable` routes, `LazyColumn`, Material 3 `TopAppBar` / `DropdownMenu` /
   `AlertDialog` / `DatePicker` / `TimePicker`, `SnackbarHost`, `MaterialTheme` in `ui/theme/*.kt`.
2. XML files that ARE allowed (config, not UI): `AndroidManifest.xml`, `res/values/strings.xml`,
   `res/values/themes.xml` (window theme only), `res/drawable/*.xml` vector icons,
   `res/mipmap-anydpi/*.xml`, `res/xml/*` backup rules.
3. The pre-merge check must print nothing (also catches these words in comments – avoid them in `app/src/main`):
   ```bash
   git ls-files | grep "res/layout"
   grep -rnE "setContentView|findViewById|Fragment|RecyclerView|ViewBinding|DataBinding" app/src/main
   ```
4. Never commit secrets (`.env`, passwords, real tokens, DB URLs). Server secrets come from env vars.
5. AI may be used for **code only**. The written report and the slides must not be AI-written.
   Every AI use is logged by the member in `AI_LOG.md`.
6. **No AI attribution in Git.** Commit messages and PR descriptions must never contain
   "Generated with Claude Code", "Co-Authored-By: <AI>" or similar lines. AI use goes in `AI_LOG.md` only.

## 3. Architecture (Android)

MVVM + offline-first, single source of truth = Room.

```
Composable Screen  <--state--  ViewModel (StateFlow<UiState>)  <--Flow--  Repository (interface)
     |  lambdas -->                 |  onXxx() -->                         |
                                                                           +--> Room (DAO)   <-- UI only ever observes this
                                                                           +--> SyncWorker --> Retrofit ApiService --> FastAPI
```

Rules:
- **One `XxxUiState` data class per screen**; ViewModel exposes a single `StateFlow<XxxUiState>` named `uiState`.
- **Route → Screen pattern** (see `app/src/main/java/com/duesoon/example/`):
  - `XxxRoute(callbacks..., viewModel = hiltViewModel())` collects with `collectAsStateWithLifecycle()`.
  - `XxxScreen(state, lambdas..., modifier)` is stateless, has `@Preview` (portrait + landscape `widthDp = 800`).
  - Screens never touch repositories or NavController; navigation lambdas come from `AppNavHost`.
- Route arguments are read in the ViewModel with `savedStateHandle.toRoute<Editor>()`.
- No business logic in composables; put pure logic in plain Kotlin functions with unit tests
  (e.g. `filterAssignments`, `AssignmentValidator`, `selectDueSoon`).
- ViewModels depend on repository **interfaces** (`AssignmentRepository`, `CourseRepository`),
  bound in `di/RepositoryModule.kt` (currently the `Fake*` versions; real `*Impl` from week 3).
- Network calls go through `safeApiCall {}` returning `NetworkResult<T>`
  (`Success | HttpError(code, message) | NoInternet | Timeout | Unknown`). ViewModels never catch network exceptions.
- Offline-first write: Repository writes to Room with `syncState = PENDING`, `updatedAt = now`,
  then enqueues unique one-time `SyncWorker` (CONNECTED constraint). SyncWorker pushes pending,
  then pulls `GET /assignments?since=lastSyncAt`; newer `updatedAt` wins.
- Errors / messages shown with `SnackbarHost` (with a "Thử lại"/Retry action when retryable).
- Colours and text styles always from `MaterialTheme`; never hard-code hex colours in screens.
- Every screen has loading, empty and error states, and must work in landscape (scrollable forms).
- Time: `java.time.Instant` in models, UTC ISO-8601 strings on the wire, display in `Asia/Ho_Chi_Minh`.

## 4. Code structure

```
DueSoon/
├── AGENTS.md / CLAUDE.md        AI context (this file)
├── README.md                    How to run
├── AI_LOG.md                    Required AI-usage log (one section per member)
├── docs/                        Team docs (Vietnamese): assignments, phases, constraints, API...
├── gradle/libs.versions.toml    ALL dependency versions live here
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/java/com/duesoon/
│       │   ├── DueSoonApp.kt            @HiltAndroidApp + HiltWorkerFactory
│       │   ├── MainActivity.kt          the only Activity: enableEdgeToEdge + setContent
│       │   ├── example/                 TEMPLATE to copy: UiState / ViewModel / Route+Screen
│       │   ├── auth/                    Login, Register, AuthViewModel, SessionManager     (Toàn)
│       │   ├── assignments/             list, search/filter, card, list-detail pane        (Khôi)
│       │   ├── editor/                  add/edit form, AssignmentValidator                 (Đăng)
│       │   ├── courses/                 shared classes, create/join dialogs, detail        (Bảo)
│       │   ├── settings/                reminder settings, logout                          (Đăng)
│       │   ├── reminder/                NotificationHelper, ReminderWorker, scheduler      (Đăng)
│       │   ├── sync/                    SyncWorker, SyncScheduler                          (Trí)
│       │   ├── navigation/              Routes, AppNavHost, DueSoonAppScaffold             (Bảo)
│       │   ├── ui/theme/                Color, Type, Theme (DueSoonTheme)                  (Bảo)
│       │   ├── ui/components/           shared composables (TopBar, EmptyState, OfflineBanner...)
│       │   ├── data/model/              UI/domain models: Assignment, Course, CourseMember
│       │   ├── data/local/              Room entities, DAOs, AppDatabase, SyncState         (Trí)
│       │   ├── data/remote/             ApiService, DTOs, NetworkResult, safeApiCall,
│       │   │                            TokenStore, AuthInterceptor                         (Toàn)
│       │   ├── data/repo/               Repository interfaces + Fake + Impl                (Trí)
│       │   └── di/                      Hilt modules: Database, Network, Repository
│       ├── debug/AndroidManifest.xml    allows cleartext HTTP to local server (debug only)
│       └── test/java/com/duesoon/       JUnit4 + kotlinx-coroutines-test (MainDispatcherRule)
└── server/
    ├── app/main.py, database.py, models.py, schemas.py, security.py
    ├── app/routers/{auth,assignments,courses}.py
    └── tests/
```

Package root: `com.duesoon`. Full per-file detail: `docs/CAU_TRUC_CODE.md`.

## 5. Tech stack & versions

Versions are pinned in `gradle/libs.versions.toml` – add new libraries there, never inline.
- AGP 9.4.1 (built-in Kotlin, no `kotlin-android` plugin), Gradle 9.6.0, Kotlin 2.4.21, KSP 2.3.16
- compileSdk/targetSdk 37, minSdk 26, Java 17
- Compose BOM 2026.09.00 (do not bump to 2026.11+ unless compileSdk 37.1 is installed by everyone)
- Material 3, material3-adaptive (ListDetailPaneScaffold), adaptive-navigation-suite (NavigationSuiteScaffold)
- Navigation Compose 2.10 (type-safe `@Serializable` routes), Hilt 2.61 + androidx.hilt 1.4 (hiltViewModel, HiltWorker)
- Room 2.8, DataStore Preferences 1.3, WorkManager 2.12
- Retrofit 3 + OkHttp 5 + kotlinx.serialization
- Tests: JUnit 4, kotlinx-coroutines-test

## 6. Commands

```bash
./gradlew assembleDebug            # build (JAVA_HOME = Android Studio's jbr if needed)
./gradlew testDebugUnitTest        # unit tests
cd server && uvicorn app.main:app --reload     # API on :8000, Swagger at /docs
cd server && pytest                             # server tests
```
Emulator reaches the local server at `http://10.0.2.2:8000/` (`BuildConfig.BASE_URL` in debug).

## 7. Ownership & status

| Member | Area | Packages |
|---|---|---|
| Tú | Backend, API doc, deploy | `server/`, `docs/API.md` |
| Toàn | Network + auth | `data.remote`, `auth`, `di.NetworkModule`, `ui.components` (OfflineBanner) |
| Trí | Architecture + data + sync | project setup, `data.local`, `data.repo`, `sync`, `di.DatabaseModule` |
| Khôi | Main list + landscape | `assignments` |
| Đăng | Form, settings, reminders | `editor`, `settings`, `reminder` |
| Bảo | Theme, navigation, shared classes | `ui.theme`, `ui.components`, `navigation`, `courses` |

The boilerplate already contains: build setup, theme, navigation with placeholder screens,
the `example` template, Room entities/DAOs, repository interfaces + fakes, `NetworkResult`,
`ApiService` + DTOs (draft), worker skeletons. Anything marked `TODO(<name> – tuần N)` is that
member's job. Keep the public names/signatures that other members depend on
(`XxxRoute` parameters, repository interfaces, `NotificationHelper.showNewClassAssignment`, routes).

## 8. How to help a team member

- Ask which member/area they are working on, then stay inside that package.
- Write small pieces, explain them (members must explain their own code in the video), and
  say which dependency to add to `libs.versions.toml` if one is needed.
- Follow the `example` package exactly for any new screen. Add `@Preview` and unit tests for logic.
- If you are about to produce XML layout or a View-based API: stop and rewrite it in Compose.
- Do not write report or slide content.
