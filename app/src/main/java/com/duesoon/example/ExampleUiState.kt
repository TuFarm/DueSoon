package com.duesoon.example

import com.duesoon.data.model.Assignment

/**
 * MẪU – UiState của một màn hình.
 *
 * Quy tắc:
 * 1. Mỗi màn hình có ĐÚNG MỘT data class UiState chứa mọi thứ màn hình cần vẽ.
 * 2. Chỉ dùng `val` + kiểu bất biến (List, không dùng MutableList).
 * 3. Luôn có đủ: trạng thái loading, dữ liệu, và thông báo lỗi/thành công ([message]).
 * 4. Giá trị mặc định = trạng thái ban đầu, để `@Preview` tạo state dễ dàng.
 */
data class ExampleUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val items: List<Assignment> = emptyList(),
    /** Thông báo một lần, hiện bằng Snackbar rồi xoá qua [ExampleViewModel.onMessageShown]. */
    val message: String? = null,
) {
    /** Giá trị suy ra từ state: tính ở đây, không tính trong Composable. */
    val remainingCount: Int get() = items.count { !it.completed }
}
