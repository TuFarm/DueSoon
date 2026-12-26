package com.duesoon.editor

import java.time.Instant

/** Lỗi từng trường; hạn trong quá khứ chỉ cảnh báo, không chặn lưu. */
data class ValidationResult(
    val titleError: String? = null,
    val dueAtError: String? = null,
    val dueAtWarning: String? = null,
) {
    val isValid: Boolean get() = titleError == null && dueAtError == null
}

/** Kiểm tra dữ liệu độc lập với Android và Compose. */
object AssignmentValidator {
    /** Đếm Unicode code point như giới hạn 100 ký tự của API. */
    fun titleLength(title: String): Int = title.trim().let { it.codePointCount(0, it.length) }

    fun validate(title: String, dueAt: Instant?, now: Instant): ValidationResult =
        ValidationResult(
            titleError = when {
                title.isBlank() -> "Vui lòng nhập tiêu đề"
                titleLength(title) > 100 -> "Tiêu đề không được quá 100 ký tự"
                else -> null
            },
            dueAtError = if (dueAt == null) "Vui lòng chọn hạn nộp" else null,
            dueAtWarning = if (dueAt != null && dueAt.isBefore(now))
                "Hạn nộp đã qua. Bạn vẫn có thể lưu." else null,
        )
}
