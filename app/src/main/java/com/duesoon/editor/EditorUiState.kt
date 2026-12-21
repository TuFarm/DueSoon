package com.duesoon.editor

import com.duesoon.data.model.Course
import java.time.Instant

/** Toàn bộ trạng thái của form; danh sách lớp lấy từ Repository. */
data class EditorUiState(
    val title: String = "",
    val note: String = "",
    val dueAt: Instant? = null,
    val courseId: String? = null,
    val courseName: String? = null,
    val courses: List<Course> = emptyList(),
    val isEditing: Boolean = false,
    val courseLocked: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val validation: ValidationResult = ValidationResult(),
    val message: String? = null,
    val saved: Boolean = false,
)
