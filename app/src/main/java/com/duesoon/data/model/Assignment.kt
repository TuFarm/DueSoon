package com.duesoon.data.model

import java.time.Instant

/**
 * Model bài tập dùng ở tầng UI và ViewModel (không phụ thuộc Room hay Retrofit).
 *
 * @property id UUID do app tạo khi thêm mới (server dùng chung id này để upsert).
 * @property courseId `null` nếu là bài cá nhân; khác `null` nếu là bài của lớp học chung.
 * @property courseName tên môn/lớp để hiển thị trên thẻ (có thể `null`).
 * @property completed trạng thái hoàn thành của người dùng hiện tại.
 */
data class Assignment(
    val id: String,
    val title: String,
    val note: String = "",
    val dueAt: Instant,
    val courseId: String? = null,
    val courseName: String? = null,
    val completed: Boolean = false,
    val updatedAt: Instant = Instant.now(),
)
