## Thay đổi gì?
<!-- Mô tả ngắn. Ví dụ: "Thêm AssignmentCard + filterAssignments (Khôi – tuần 2)" -->

## Ảnh chụp (nếu có giao diện)
<!-- Dọc và ngang -->

## Checklist (xem docs/RANG_BUOC.md)
- [ ] `./gradlew assembleDebug testDebugUnitTest` pass
- [ ] Không có `res/layout/`; lệnh grep `setContentView|findViewById|Fragment|RecyclerView|ViewBinding|DataBinding` trên `app/src/main` ra rỗng
- [ ] Màn hình theo mẫu Route → Screen; Screen không gọi Repository trực tiếp
- [ ] Có `@Preview`; chạy được cả dọc và ngang
- [ ] Có trạng thái loading / empty / error; lỗi hiện bằng Snackbar
- [ ] Màu và chữ lấy từ `MaterialTheme`, không viết cứng mã màu
- [ ] Có KDoc ngắn; có unit test cho logic
- [ ] Không đổi "hợp đồng" chung (interface Repository, Routes, chữ ký XxxRoute, DTO/API) mà chưa báo nhóm
- [ ] Đã ghi `AI_LOG.md` nếu có dùng AI
- [ ] Tôi giải thích được code này mà không cần nhìn AI
