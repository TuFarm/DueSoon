package com.duesoon.assignments

import com.duesoon.data.model.Assignment

/**
 * Bộ lọc trạng thái hoàn thành của bài tập trên màn hình danh sách.
 */
enum class StatusFilter {
    ALL,
    INCOMPLETE,
    COMPLETED,
}

/**
 * Thứ tự sắp xếp danh sách bài tập theo hạn nộp.
 */
enum class SortOrder {
    DUE_ASC,
    DUE_DESC,
}

/**
 * Lọc danh sách bài tập theo từ khoá tiêu đề (không phân biệt hoa/thường),
 * lớp học ([courseId]) và trạng thái hoàn thành ([status]), sau đó sắp xếp
 * theo hạn nộp ([Assignment.dueAt]) theo [sortOrder] (mặc định tăng dần).
 */
fun filterAssignments(
    list: List<Assignment>,
    query: String = "",
    courseId: String? = null,
    status: StatusFilter = StatusFilter.ALL,
    sortOrder: SortOrder = SortOrder.DUE_ASC,
): List<Assignment> {
    val trimmedQuery = query.trim()
    val filtered = list.filter { assignment ->
        val matchesQuery = trimmedQuery.isEmpty() ||
            assignment.title.contains(trimmedQuery, ignoreCase = true)
        val matchesCourse = courseId == null || assignment.courseId == courseId
        val matchesStatus = when (status) {
            StatusFilter.ALL -> true
            StatusFilter.INCOMPLETE -> !assignment.completed
            StatusFilter.COMPLETED -> assignment.completed
        }
        matchesQuery && matchesCourse && matchesStatus
    }
    return when (sortOrder) {
        SortOrder.DUE_ASC -> filtered.sortedBy { it.dueAt }
        SortOrder.DUE_DESC -> filtered.sortedByDescending { it.dueAt }
    }
}
