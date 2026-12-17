package com.duesoon.data.model

/**
 * Lớp học chung (tính năng sáng tạo của nhóm).
 *
 * @property code mã môn, ví dụ "IT133IU".
 * @property joinCode mã 6 ký tự chữ/số in hoa để người khác tham gia lớp.
 * @property isOwner người dùng hiện tại có phải lớp trưởng (owner) không.
 */
data class Course(
    val id: String,
    val name: String,
    val code: String,
    val joinCode: String,
    val isOwner: Boolean,
)

/** Một thành viên của lớp kèm tiến độ – chỉ owner xem được. */
data class CourseMember(
    val userId: String,
    val displayName: String,
    val email: String,
    val isOwner: Boolean,
    val completedCount: Int,
    val totalCount: Int,
)
