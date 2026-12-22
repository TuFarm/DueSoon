# DueSoon – Tổng quan dự án

> IT133IU – Mobile Application Development – Group Project 2026
> Thành viên: Tú, Toàn, Trí, Khôi, Đăng, Bảo

## 1. DueSoon là gì?

DueSoon là app Android giúp sinh viên theo dõi hạn nộp bài tập. Mở app là thấy ngay còn bao nhiêu bài, bài nào sắp đến hạn, bài nào đã quá hạn. Tối đến app nhắc những bài sắp tới hạn trong 24 giờ.

Điểm sáng tạo của nhóm là **lớp học chung**. Lớp trưởng tạo một lớp và nhận mã tham gia 6 ký tự. Các bạn khác nhập mã để vào lớp. Khi lớp trưởng đăng bài, bài đó xuất hiện trên máy mọi thành viên kèm thông báo. Lớp trưởng xem được tiến độ hoàn thành của từng người.

## 2. Tính năng

| Nhóm tính năng | Chi tiết | Người làm |
|---|---|---|
| Tài khoản | Đăng ký, đăng nhập (JWT), tự đăng xuất khi token hết hạn | Toàn, Tú |
| Danh sách bài tập | Tìm kiếm, lọc theo môn/trạng thái, sắp xếp theo hạn, đánh dấu xong, kéo để đồng bộ | Khôi |
| Thêm / sửa bài | Form có kiểm tra lỗi, chọn ngày giờ bằng DatePicker/TimePicker | Đăng |
| Offline-first | Dùng được khi mất mạng, có mạng lại thì tự đồng bộ | Trí |
| Nhắc nhở | Thông báo hằng ngày theo giờ người dùng chọn; bấm vào mở đúng bài | Đăng |
| Lớp học chung | Tạo lớp, tham gia bằng mã, đăng bài cho lớp, xem tiến độ thành viên | Bảo, Tú |
| Giao diện thích ứng | Dọc: bottom bar. Ngang/tablet: navigation rail, danh sách + chi tiết song song | Bảo, Khôi |
| Xử lý lỗi | Banner mất mạng, Snackbar có nút "Thử lại", trạng thái loading/empty/error | Toàn + mọi người |

## 3. Luồng sử dụng chính

1. Mở app, đăng nhập hoặc đăng ký, vào tab **Bài tập**.
2. Bấm nút **+** để mở form, nhập tiêu đề, môn, hạn nộp rồi lưu. Bài mới hiện ngay, kể cả khi offline.
3. Tick checkbox để đánh dấu hoàn thành. Số bài còn lại trên thanh tiêu đề giảm theo.
4. Tab **Lớp học**: tạo lớp (nhận mã, sao chép/chia sẻ) hoặc tham gia lớp bằng mã.
5. Lớp trưởng mở lớp, bấm "Đăng bài". Máy các thành viên nhận bài và thông báo sau lần đồng bộ kế tiếp.
6. Tab **Cài đặt**: bật nhắc nhở, chọn giờ nhắc, đăng xuất.

## 4. Kiến trúc tổng thể

```
┌──────────────────────────── Android app (Kotlin + Compose) ─────────────────────────────┐
│  Screen (@Composable, stateless)                                                         │
│     ▲ state            │ sự kiện (lambda)                                                │
│  ViewModel (StateFlow<UiState>)                                                          │
│     ▲ Flow             │ gọi hàm                                                         │
│  Repository (interface) ──► Room (nguồn dữ liệu duy nhất cho UI)                         │
│                          └─► WorkManager: SyncWorker ──► Retrofit ApiService ──┐         │
└────────────────────────────────────────────────────────────────────────────────┼─────────┘
                                                                                 │ HTTPS + JWT
                                                   ┌─────────────────────────────▼─────────┐
                                                   │ FastAPI server  ──►  MySQL (5 bảng)   │
                                                   └───────────────────────────────────────┘
```

- **MVVM**: UI chỉ hiển thị state và gửi sự kiện, còn logic nằm ở ViewModel và Repository.
- **Offline-first**: UI chỉ đọc Room. Khi sửa dữ liệu, app ghi vào Room trước với trạng thái `PENDING`, sau đó SyncWorker mới đẩy lên server.
- **Xung đột dữ liệu**: bản nào có `updatedAt` mới hơn thì giữ bản đó.

Chi tiết: [CAU_TRUC_CODE.md](CAU_TRUC_CODE.md). API: [API.md](API.md).

## 5. Bản đồ tài liệu

| File | Nội dung |
|---|---|
| [TONG_QUAN.md](TONG_QUAN.md) | File này: dự án là gì, tính năng, kiến trúc |
| [PHAN_CONG.md](PHAN_CONG.md) | Việc của từng người, package phụ trách, unit test bắt buộc |
| [GIAI_DOAN.md](GIAI_DOAN.md) | 6 giai đoạn (tuần 1–6), mốc bàn giao giữa các thành viên |
| [RANG_BUOC.md](RANG_BUOC.md) | Quy tắc bắt buộc: không XML, kiến trúc, checklist PR, quy tắc dùng AI |
| [CAU_TRUC_CODE.md](CAU_TRUC_CODE.md) | Cây thư mục, mẫu Route → Screen, thêm màn hình mới thế nào |
| [API.md](API.md) | Danh sách endpoint + JSON mẫu, quy tắc đồng bộ (v1, Tú giữ) |
| [DEPLOY.md](DEPLOY.md) | Deploy server lên máy host qua Cloudflare Tunnel, tài khoản demo |
| [AI_CONTEXT.md](AI_CONTEXT.md) | Khối ngữ cảnh để dán vào ChatGPT/Claude/Gemini + mẹo prompt |
| [PROMPTS.md](PROMPTS.md) | Prompt AI gợi ý cho từng thành viên |
| [../AGENTS.md](../AGENTS.md) | Ngữ cảnh tiếng Anh cho AI agent tự đọc (Claude Code, Copilot...) |
| [../AI_LOG.md](../AI_LOG.md) | Nhật ký dùng AI (bắt buộc, đưa vào Appendix report) |
