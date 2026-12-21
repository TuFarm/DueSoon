package com.duesoon.assignments

import com.duesoon.data.model.Assignment
import java.util.Locale

/** Completion filter for the assignment list. */
enum class StatusFilter {
    ALL,
    INCOMPLETE,
    COMPLETED,
}

/** Filters assignments by title, course, and completion, keeping the nearest due date first. */
fun filterAssignments(
    list: List<Assignment>,
    query: String,
    courseId: String?,
    status: StatusFilter,
): List<Assignment> {
    val normalizedQuery = query.trim().lowercase(Locale.ROOT)
    return list.asSequence()
        .filter { courseId == null || it.courseId == courseId }
        .filter {
            when (status) {
                StatusFilter.ALL -> true
                StatusFilter.INCOMPLETE -> !it.completed
                StatusFilter.COMPLETED -> it.completed
            }
        }
        .filter {
            normalizedQuery.isEmpty() ||
                it.title.lowercase(Locale.ROOT).contains(normalizedQuery) ||
                it.courseName.orEmpty().lowercase(Locale.ROOT).contains(normalizedQuery)
        }
        .sortedBy { it.dueAt }
        .toList()
}
