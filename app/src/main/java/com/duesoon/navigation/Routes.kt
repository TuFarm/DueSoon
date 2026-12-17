package com.duesoon.navigation

import kotlinx.serialization.Serializable

// Route type-safe cho Navigation Compose. Mỗi màn hình = một object/class @Serializable.
// Tham số của route được đọc trong ViewModel bằng `savedStateHandle.toRoute<XxxRoute>()`.
// Owner: Bảo. Thêm route mới -> báo nhóm và cập nhật docs/CAU_TRUC_CODE.md.

@Serializable
data object Login

@Serializable
data object Register

@Serializable
data object AssignmentList

/**
 * Form thêm/sửa bài tập (Đăng).
 * @param assignmentId khác `null` = chế độ sửa.
 * @param courseId khác `null` = lớp trưởng đăng bài cho lớp (Bảo mở từ CourseDetail).
 */
@Serializable
data class Editor(val assignmentId: String? = null, val courseId: String? = null)

@Serializable
data object Courses

@Serializable
data class CourseDetail(val courseId: String)

@Serializable
data object Settings
