# DueSoon API

> **v1 – đã rà (tuần 1)**, dựng từ Phụ lục B. Người giữ tài liệu: **Tú**.
> Đổi API thì phải sửa **cùng lúc** 3 chỗ: file này, `server/app/schemas.py`, `app/.../data/remote/dto/*.kt` + `ApiService.kt`.

## Quy ước chung

- Base URL: debug `http://10.0.2.2:8000/` (emulator → máy tính); release `https://public-diane-languages-processes.trycloudflare.com/` qua Cloudflare quick tunnel trên máy host. Địa chỉ `trycloudflare.com` đổi khi tunnel chạy lại; địa chỉ đang dùng luôn là `BASE_URL` release trong `app/build.gradle.kts` (xem `docs/DEPLOY.md`).
- JSON dùng `snake_case`. Thời gian là chuỗi ISO-8601 UTC, ví dụ `"2026-12-20T16:59:00Z"`.
  - Server **luôn trả** thời gian có `Z`, có thể kèm phần lẻ giây (`"2026-12-20T16:59:00.123000Z"`); `Instant.parse` đọc được cả hai.
  - App nên gửi lên dạng có `Z` (`Instant.toString()`). Nếu gửi múi giờ khác (`+07:00`), server tự đổi về UTC; nếu thiếu múi giờ, server coi là UTC.
- ID là UUID dạng chuỗi. **ID bài tập do app tạo** (để tạo được bài khi offline rồi upsert).
- Mọi endpoint trừ `/auth/*` cần header `Authorization: Bearer <access_token>`.
- Lỗi luôn có dạng `{"detail": "..."}` với mã HTTP chuẩn:

| Mã | Khi nào |
|---|---|
| 400 / 422 | Dữ liệu gửi lên sai |
| 401 | Chưa đăng nhập, token sai/hết hạn, sai mật khẩu |
| 403 | Không có quyền (ví dụ không phải owner của lớp) |
| 404 | Không tìm thấy (ví dụ join code sai) |
| 409 | Trùng (email đã tồn tại, đã là thành viên lớp) |
| 500 | Lỗi server |

## Danh sách endpoint

| Method | Endpoint | Mô tả |
|---|---|---|
| POST | `/auth/register` | Đăng ký, trả về token |
| POST | `/auth/login` | Đăng nhập, trả về token |
| GET | `/me` | Thông tin người dùng hiện tại |
| GET | `/assignments?since=<time>` | Bài thay đổi sau `since` (cá nhân + các lớp đã tham gia), gồm cả bản đã xoá mềm |
| PUT | `/assignments/{id}` | Tạo hoặc cập nhật (upsert) |
| DELETE | `/assignments/{id}` | Xoá mềm |
| PUT | `/assignments/{id}/status` | Cập nhật trạng thái hoàn thành của người dùng hiện tại |
| POST | `/courses` | Tạo lớp, server sinh `join_code` |
| POST | `/courses/join` | Tham gia lớp bằng `join_code` |
| GET | `/courses` | Các lớp đã tham gia |
| GET | `/courses/{id}/members` | Thành viên + tiến độ (chỉ owner) |
| GET | `/health` | Kiểm tra server sống |

---

## Auth

### POST /auth/register
```json
// Request
{ "email": "tu@example.com", "password": "secret123", "display_name": "Tú" }
// 201 Response
{ "access_token": "eyJhbGciOi...", "token_type": "bearer" }
```
Lỗi: `409` email đã tồn tại; `422` email sai định dạng / mật khẩu < 6 ký tự.

### POST /auth/login
```json
// Request
{ "email": "tu@example.com", "password": "secret123" }
// 200 Response
{ "access_token": "eyJhbGciOi...", "token_type": "bearer" }
```
Lỗi: `401` sai email hoặc mật khẩu.

### GET /me
```json
// 200 Response
{ "id": "6f1c...-uuid", "email": "tu@example.com", "display_name": "Tú" }
```

## Assignments

### GET /assignments?since=2026-12-17T00:00:00Z
`since` bỏ trống thì lấy tất cả. Kết quả gồm cả bài có `deleted = true` để app xoá bản local.
```json
// 200 Response
[
  {
    "id": "0b6e6a4e-2f0c-4a43-9b1e-1f2d3c4b5a69",
    "title": "Lab 3 – Jetpack Compose",
    "note": "Nộp trên Blackboard",
    "due_at": "2026-12-20T16:59:00Z",
    "course_id": "c1a2...-uuid",
    "owner_id": "6f1c...-uuid",
    "completed": false,
    "updated_at": "2026-12-17T08:30:00Z",
    "deleted": false
  }
]
```
`completed` là trạng thái của **người gọi API** (bảng `assignment_status`).

Bài được trả về khi người gọi **thấy** bài đó (bài cá nhân của mình, hoặc bài của lớp mình đang là thành viên) **và** một trong ba điều sau xảy ra sau `since`:
- bài được tạo / sửa / xoá trên server, hoặc
- trạng thái hoàn thành **của chính người gọi** thay đổi. Nhờ vậy đánh dấu "xong" trên máy A sẽ đồng bộ sang máy B, hoặc
- người gọi **mới vào lớp** của bài đó. Nhờ vậy người vào lớp muộn vẫn nhận được các bài cũ của lớp.

**Hai loại thời gian (quan trọng cho SyncWorker):**
- `updated_at` mà app **gửi lên** (PUT) = giờ sửa trên điện thoại. Server chỉ dùng nó để so "bản mới hơn thắng".
- `updated_at` mà server **trả về** (GET và PUT) = **giờ server** gần nhất có thay đổi liên quan tới bài đó với người gọi. `since` cũng được so với giờ server.
- Vì sao: bài sửa offline lúc 10:00 nhưng 12:00 mới đẩy lên, nếu lọc theo giờ điện thoại thì máy khác (đã đồng bộ tới 11:00) sẽ bỏ sót bài đó.
- App chỉ cần: **`lastSyncAt` = `updated_at` lớn nhất trong kết quả GET** (danh sách rỗng thì giữ nguyên), lần sau gửi lại làm `since`. So sánh bằng `Instant`, không so chuỗi (server có thể bỏ phần lẻ giây khi bằng 0).
- Một bài có thể được trả lại lần nữa ở lần đồng bộ sau; app ghi đè bản giống hệt là vô hại.
- **Khi pull, app không so `updated_at` với bản local** (hai đồng hồ khác nhau): ghi đè bản local đang SYNCED, giữ nguyên bản đang PENDING/DELETED. Push chạy trước pull, nên xung đột do server quyết ở PUT ("bản mới hơn thắng") và PUT trả lại bản đúng để app lưu.

### PUT /assignments/{id}
Upsert theo UUID do app tạo. Bài có `course_id` thì chỉ owner của lớp được tạo/sửa.
```json
// Request
{
  "title": "Lab 3 – Jetpack Compose",
  "note": "Nộp trên Blackboard",
  "due_at": "2026-12-20T16:59:00Z",
  "course_id": null,
  "updated_at": "2026-12-17T08:30:00Z"
}
// 200 Response: một AssignmentOut như ở GET
```
Lỗi: `403` không phải owner của lớp; `404` `course_id` không tồn tại; `422` `{id}` không phải UUID.

Quy tắc:
- Bài **chưa có** trên server → tạo mới, `owner_id` = người gọi.
- Bài **đã có**:
  - Bài cá nhân của người khác → `403`. Bài lớp → chỉ owner của lớp sửa được (`403`).
  - Không cho đổi `course_id` của bài đã có (giữ giá trị cũ, bỏ qua giá trị gửi lên).
  - **Bản mới hơn thắng:** nếu `updated_at` gửi lên **cũ hơn hoặc bằng** bản trên server thì server **không ghi**, vẫn trả `200` kèm bản hiện tại của server để app cập nhật lại Room.
  - Bài đã xoá mềm mà được PUT với `updated_at` mới hơn → khôi phục (`deleted = false`).

### DELETE /assignments/{id}
Xoá mềm (`deleted = true`). Trả `204 No Content`.
Bản sửa offline có giờ sửa **trước** lúc xoá sẽ không làm bài sống lại; chỉ bản sửa sau lúc xoá mới khôi phục bài.
Cùng quyền như PUT (bài cá nhân: chủ bài; bài lớp: owner của lớp), sai quyền → `403`.
Bài không tồn tại hoặc đã xoá → vẫn `204` (xoá lặp lại không lỗi, để SyncWorker đẩy lại an toàn).

### PUT /assignments/{id}/status
```json
// Request
{ "completed": true, "updated_at": "2026-12-17T09:00:00Z" }
```
Trả `204 No Content`. Chỉ người thấy bài (chủ bài cá nhân / thành viên lớp) được gọi; không thấy bài → `404`.
Cũng áp dụng "bản mới hơn thắng": `updated_at` cũ hơn hoặc bằng bản trên server thì bỏ qua (vẫn `204`).
Bài đã xoá mềm → bỏ qua, vẫn `204` (để SyncWorker không thử lại mãi).
Chỉ đổi trạng thái **của người gọi**; bài chung không bị coi là "đã sửa", nên các thành viên khác không phải tải lại.

## Courses

### POST /courses
```json
// Request
{ "name": "Mobile App Development", "code": "IT133IU" }
// 201 Response
{ "id": "c1a2...-uuid", "name": "Mobile App Development", "code": "IT133IU", "join_code": "MAD26A", "is_owner": true }
```
`join_code`: 6 ký tự `A-Z0-9`, duy nhất (server thử lại nếu trùng). Người tạo tự thành thành viên với `role = "OWNER"`.
Lỗi: `422` `name`/`code` trống (server tự cắt khoảng trắng hai đầu).

### POST /courses/join
```json
// Request
{ "join_code": "MAD26A" }
// 200 Response: CourseOut với "is_owner": false
```
Lỗi: `404` mã sai; `409` đã là thành viên (kể cả owner tự join lớp của mình).
Mã không phân biệt hoa/thường (server đổi sang chữ hoa trước khi tìm). Mã không đủ 6 ký tự → `422`.
Sau khi tham gia, các bài cũ của lớp sẽ đến ở lần `GET /assignments?since=...` tiếp theo, không cần gọi thêm API.

### GET /courses
```json
// 200 Response
[ { "id": "c1a2...", "name": "Mobile App Development", "code": "IT133IU", "join_code": "MAD26A", "is_owner": true } ]
```

### GET /courses/{id}/members
Chỉ owner gọi được (`403` nếu không phải owner, `404` nếu lớp không tồn tại).
`total_count` = số bài **chưa xoá** của lớp; `completed_count` = số bài trong đó thành viên đã đánh dấu xong. Owner cũng có trong danh sách và luôn đứng đầu; các thành viên còn lại xếp theo thứ tự vào lớp.
```json
// 200 Response
[
  { "user_id": "6f1c...", "display_name": "Tú", "email": "tu@example.com", "role": "OWNER", "completed_count": 2, "total_count": 2 },
  { "user_id": "9a0b...", "display_name": "Khôi", "email": "khoi@example.com", "role": "MEMBER", "completed_count": 1, "total_count": 2 }
]
```

---

## Cơ sở dữ liệu (Phụ lục A)

### MySQL (server)
| Bảng | Cột chính |
|---|---|
| `users` | id, email (unique, lưu chữ thường), password_hash (bcrypt), display_name, created_at |
| `courses` | id, name, code, join_code (unique, 6 ký tự), owner_id → users, created_at |
| `course_members` | course_id, user_id, role (OWNER/MEMBER), joined_at |
| `assignments` | id (UUID), title, note, due_at, course_id (null = bài cá nhân), owner_id, updated_at (giờ sửa ở app), server_updated_at (giờ server, dùng cho `since`), deleted (bool) |
| `assignment_status` | assignment_id, user_id, completed (bool), updated_at (giờ sửa ở app), server_updated_at (giờ server) |

Mọi cột thời gian lưu dạng UTC (MySQL `DATETIME(6)`, không kèm múi giờ); server tự gắn UTC khi đọc ra.

### Room (app)
| Entity | Cột chính |
|---|---|
| `AssignmentEntity` | id (UUID tạo ở app), title, note, dueAt, courseId?, completed, updatedAt, syncState (SYNCED/PENDING/DELETED) |
| `CourseEntity` | id, name, code, joinCode, isOwner |
