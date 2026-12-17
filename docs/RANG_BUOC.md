# Ràng buộc của dự án

Đây là các quy tắc **bắt buộc**. Vi phạm có thể bị trừ điểm, có quy tắc vi phạm là 0 điểm. Reviewer từ chối PR nếu PR vi phạm.

## 1. Chỉ dùng Kotlin + Jetpack Compose (không XML layout)

Thầy yêu cầu giao diện viết hoàn toàn bằng Kotlin + Jetpack Compose.

### 1.1. Không được dùng → Thay bằng

| Không dùng | Thay bằng (Compose) |
|---|---|
| File layout XML trong `res/layout/` | Hàm `@Composable` |
| `setContentView(R.layout...)`, `findViewById` | `setContent { DueSoonTheme { AppNavHost() } }` trong `MainActivity` |
| ViewBinding, DataBinding | State trong ViewModel + `collectAsStateWithLifecycle()` |
| Fragment, nhiều Activity | Một `MainActivity` duy nhất + Navigation Compose |
| Navigation XML (`nav_graph.xml`) | `NavHost` với route `@Serializable` (type-safe) |
| RecyclerView + Adapter | `LazyColumn` / `LazyVerticalGrid` |
| `res/menu/*.xml`, Toolbar XML | `TopAppBar`, `DropdownMenu`, `NavigationBar` Material 3 |
| AlertDialog, DatePickerDialog kiểu View | `AlertDialog`, `DatePicker`, `TimePicker` của Compose Material 3 |
| Toast cho lỗi | `SnackbarHost` trong `Scaffold` |
| Style/màu giao diện trong XML | `Color.kt`, `Type.kt`, `Theme.kt` (`MaterialTheme`) |

### 1.2. File XML vẫn được giữ (cấu hình, không phải giao diện)

- `AndroidManifest.xml`: Activity, quyền (INTERNET, POST_NOTIFICATIONS), deep link.
- `res/values/strings.xml`: chuỗi văn bản.
- `res/values/themes.xml`: **chỉ** theme cửa sổ lúc khởi động (parent `android:Theme.Material.Light.NoActionBar`). Màu giao diện nằm trong `Theme.kt`.
- `res/drawable/*.xml`, `res/mipmap-anydpi/*.xml`: icon vector, icon app.
- `res/xml/*`: cấu hình sao lưu (nếu cần).

### 1.3. Kiểm tra trước khi merge (Trí và Bảo chịu trách nhiệm)

Chạy ở thư mục gốc. **Cả hai lệnh phải không in ra gì:**

```bash
git ls-files | grep "res/layout"
grep -rnE "setContentView|findViewById|Fragment|RecyclerView|ViewBinding|DataBinding" app/src/main
```

> Lệnh 2 bắt cả những từ này nằm trong **comment/KDoc**, nên trong `app/src/main` đừng viết comment kiểu "không dùng Fragment".

## 2. Kiến trúc

1. **MVVM**: mỗi màn hình có `XxxUiState` (data class), `XxxViewModel` (`@HiltViewModel`, công khai một `StateFlow<XxxUiState>`), `XxxRoute` và `XxxScreen`. Làm theo package `example`.
2. **Route → Screen**: chỉ `Route` mới gọi `hiltViewModel()`. `Screen` là stateless và có `@Preview`.
3. Screen **không** gọi Repository và **không** giữ NavController. Điều hướng đi qua lambda mà `AppNavHost` truyền vào.
4. ViewModel chỉ phụ thuộc **interface** Repository. Việc đổi Fake sang Impl chỉ làm trong `di/RepositoryModule.kt`.
5. **Offline-first**: UI chỉ đọc Room. Khi ghi, đặt `syncState = PENDING` rồi để SyncWorker đồng bộ.
6. Mọi lời gọi mạng đều qua `safeApiCall` và trả về `NetworkResult`. ViewModel không try/catch lỗi mạng.
7. Logic thuần (lọc, kiểm tra input, chọn bài cần nhắc) viết thành hàm Kotlin thuần và **có unit test**.
8. Không đổi tên/tham số của các "hợp đồng" chung khi chưa báo nhóm: interface Repository, `Routes.kt`, chữ ký `XxxRoute(...)`, `NotificationHelper.showNewClassAssignment`, DTO/`API.md`.

## 3. Giao diện

- Màu và chữ lấy từ `MaterialTheme.colorScheme` / `MaterialTheme.typography`, **không** viết cứng mã màu.
- Màn hình nào cũng phải có trạng thái **loading, empty, error**. Lỗi hiện bằng Snackbar, kèm nút "Thử lại" nếu thử lại được.
- Chạy được cả **dọc và ngang**: form có `verticalScroll`, có `@Preview` landscape (`widthDp = 800`), giữ state khi xoay (`rememberSaveable` / `SavedStateHandle`).
- `LazyColumn` dùng `items(key = { it.id })`.
- Chuỗi hiển thị nên đặt trong `strings.xml` (dùng `stringResource`).

## 4. Code và Git

- Version thư viện chỉ khai báo trong `gradle/libs.versions.toml`.
- Không commit secret: `.env`, mật khẩu, token thật, link database. Server đọc secret từ biến môi trường.
- Không push thẳng lên `main`. Tạo nhánh `ten/tinh-nang` (ví dụ `khoi/list-filter`), mở PR, cần **1 người review** và CI xanh mới merge.
- Commit nhỏ, message rõ (ví dụ `feat(editor): validate blank title`).
- **Không** ghi dòng "Generated with Claude Code", "Co-Authored-By: Claude/AI..." hay tương tự vào commit và PR. Việc dùng AI chỉ khai báo trong `AI_LOG.md`.
- Class public có KDoc ngắn; hàm ngắn, một việc.
- Trước khi mở PR: `./gradlew assembleDebug testDebugUnitTest` phải pass.

## 5. Checklist review Pull Request

- [ ] Không có file trong `res/layout/`, không có `setContentView`, Fragment, RecyclerView (2 lệnh mục 1.3 không ra gì).
- [ ] Màn hình theo mẫu Route → Screen; Screen không gọi Repository trực tiếp.
- [ ] Có `@Preview`; chạy thử được cả dọc và ngang.
- [ ] Có trạng thái loading, empty, error; lỗi hiện bằng Snackbar.
- [ ] Màu và chữ lấy từ `MaterialTheme`, không viết cứng mã màu.
- [ ] Có KDoc ngắn; có unit test cho phần logic.
- [ ] Người viết **giải thích được code của mình mà không cần nhìn AI**.
- [ ] Đã ghi `AI_LOG.md` nếu có dùng AI.

## 6. Quy tắc dùng AI theo đề bài (vi phạm bị 0 điểm)

- ✅ Được dùng AI để viết code, tìm thông tin và nguồn tham khảo.
- ❌ **Không** dùng AI để viết bất kỳ phần nào của report.
- ❌ **Không** dùng AI để làm slide.
- ⚠️ Toàn bộ nội dung trong `docs/`, `README.md`, `AGENTS.md` do AI soạn khi dựng boilerplate. **Không được chép vào report/slide.** Đọc để hiểu, rồi tự viết lại bằng lời của mình.
- ✅ **Bắt buộc** khai báo việc dùng AI trong Appendix của report. Mỗi người ghi vào [`AI_LOG.md`](../AI_LOG.md): ngày, công cụ, dùng làm gì, file liên quan, mình đã sửa/kiểm tra gì.
- Không dán mật khẩu, token thật hay link database vào AI.

## 7. Công nghệ đã chốt (không tự ý đổi)

| Phần | Công nghệ |
|---|---|
| App | Kotlin, Jetpack Compose, Material 3, material3-adaptive, Navigation Compose (type-safe) |
| DI | Hilt (KSP) |
| Dữ liệu | Room, Preferences DataStore, WorkManager |
| Mạng | Retrofit + OkHttp + kotlinx.serialization |
| Test | JUnit4 + kotlinx-coroutines-test |
| Server | Python FastAPI + SQLAlchemy + MySQL, JWT. Nếu thầy yêu cầu mọi phần đều là Kotlin thì chuyển sang Ktor |
| Build | AGP 9.4.1, Gradle 9.6.0, compileSdk 37, minSdk 26, Compose BOM 2026.09.00 |

> Compose BOM 2026.11 trở lên (Compose 1.13) đòi compileSdk **37.1**. Chỉ nâng BOM khi cả nhóm đã cài SDK Platform 37.1.
