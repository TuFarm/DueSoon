# DueSoon API

> **BẢN NHÁP** dựng từ Phụ lục B. Người giữ tài liệu: **Tú**. Chốt vào cuối tuần 1.
> Đổi API thì phải sửa **cùng lúc** 3 chỗ: file này, `server/app/schemas.py`, `app/.../data/remote/dto/*.kt` + `ApiService.kt`.

## Quy ước chung

- Base URL: debug `http://10.0.2.2:8000/` (emulator → máy tính), release là URL deploy (tuần 4).
- JSON dùng `snake_case`. Thời gian là chuỗi ISO-8601 UTC, ví dụ `"2026-12-20T16:59:00Z"`.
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
Lỗi: `403` không phải owner của lớp; `404` `course_id` không tồn tại.

### DELETE /assignments/{id}
Xoá mềm (`deleted = true`, cập nhật `updated_at`). Trả `204 No Content`.

### PUT /assignments/{id}/status
```json
// Request
{ "completed": true, "updated_at": "2026-12-17T09:00:00Z" }
```
Trả `204 No Content`.

## Courses

### POST /courses
```json
// Request
{ "name": "Mobile App Development", "code": "IT133IU" }
// 201 Response
{ "id": "c1a2...-uuid", "name": "Mobile App Development", "code": "IT133IU", "join_code": "MAD26A", "is_owner": true }
```
`join_code`: 6 ký tự `A-Z0-9`, duy nhất (server thử lại nếu trùng).

### POST /courses/join
```json
// Request
{ "join_code": "MAD26A" }
// 200 Response: CourseOut với "is_owner": false
```
Lỗi: `404` mã sai; `409` đã là thành viên.

### GET /courses
```json
// 200 Response
[ { "id": "c1a2...", "name": "Mobile App Development", "code": "IT133IU", "join_code": "MAD26A", "is_owner": true } ]
```

### GET /courses/{id}/members
Chỉ owner gọi được (`403` nếu không phải owner).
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
| `users` | id, email (unique), password_hash, display_name, created_at |
| `courses` | id, name, code, join_code (unique, 6 ký tự), owner_id → users, created_at |
| `course_members` | course_id, user_id, role (OWNER/MEMBER), joined_at |
| `assignments` | id (UUID), title, note, due_at, course_id (null = bài cá nhân), owner_id, updated_at, deleted (bool) |
| `assignment_status` | assignment_id, user_id, completed (bool), updated_at |

### Room (app)
| Entity | Cột chính |
|---|---|
| `AssignmentEntity` | id (UUID tạo ở app), title, note, dueAt, courseId?, completed, updatedAt, syncState (SYNCED/PENDING/DELETED) |
| `CourseEntity` | id, name, code, joinCode, isOwner |
