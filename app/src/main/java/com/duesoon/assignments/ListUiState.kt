package com.duesoon.assignments

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.duesoon.data.model.Assignment
import com.duesoon.data.model.Course
import com.duesoon.ui.components.UiMessage

/**
 * Trạng thái giao diện bất biến duy nhất của màn hình danh sách và chi tiết bài tập.
 *
 * `@Immutable` giúp Compose bỏ qua recomposition không cần thiết khi tham chiếu [ListUiState]
 * hoặc các danh sách con không thay đổi.
 */
@Immutable
data class ListUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val items: List<Assignment> = emptyList(),
    val courses: List<Course> = emptyList(),
    val totalCount: Int = 0,
    val remainingCount: Int = 0,
    val query: String = "",
    val selectedCourseId: String? = null,
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val sortOrder: SortOrder = SortOrder.DUE_ASC,
    val selectedAssignmentId: String? = null,
    val selectedAssignment: Assignment? = null,
    val canModifySelected: Boolean = false,
    @param:StringRes val loadErrorRes: Int? = null,
    val message: UiMessage? = null,
) {
    /** `true` nếu người dùng đang nhập từ khoá hoặc bật chip lọc khác mặc định. */
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            selectedCourseId != null ||
            statusFilter != StatusFilter.ALL
}
