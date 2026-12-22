package com.duesoon.assignments

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.data.model.Course
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.CourseRepository
import com.duesoon.ui.components.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel của màn hình danh sách & chi tiết bài tập: kết hợp luồng bài tập, danh sách lớp,
 * bài tập đang chọn (lưu qua [SavedStateHandle]), từ khoá tìm kiếm, bộ lọc và thứ tự sắp xếp
 * thành một [StateFlow] duy nhất.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ListViewModel @Inject constructor(
    private val assignmentRepository: AssignmentRepository,
    private val courseRepository: CourseRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private data class FilterState(
        val query: String = "",
        val courseId: String? = null,
        val status: StatusFilter = StatusFilter.ALL,
        val sortOrder: SortOrder = SortOrder.DUE_ASC,
    )

    private data class FeedbackState(
        val isRefreshing: Boolean = false,
        val message: UiMessage? = null,
    )

    private sealed interface AssignmentsLoadResult {
        data object Loading : AssignmentsLoadResult
        data class Success(val items: List<Assignment>) : AssignmentsLoadResult
        data class Error(@param:StringRes val errorRes: Int) : AssignmentsLoadResult
    }

    private sealed interface RetryableAction {
        data object Refresh : RetryableAction
        data class ToggleDone(val id: String, val done: Boolean) : RetryableAction
        data class Delete(val id: String) : RetryableAction
    }

    private val reloadTrigger = MutableStateFlow(0)
    private val filters = MutableStateFlow(FilterState())
    private val feedback = MutableStateFlow(FeedbackState())
    private val selectedIdFlow: StateFlow<String?> =
        savedStateHandle.getStateFlow<String?>(SELECTED_ASSIGNMENT_ID_KEY, null)
    private var pendingRetryAction: RetryableAction? = null

    private val assignmentsFlow: Flow<AssignmentsLoadResult> = reloadTrigger.flatMapLatest {
        assignmentRepository.observeAssignments()
            .map<List<Assignment>, AssignmentsLoadResult> { AssignmentsLoadResult.Success(it) }
            .onStart { emit(AssignmentsLoadResult.Loading) }
            .catch { emit(AssignmentsLoadResult.Error(R.string.assignment_err_load)) }
    }

    private val coursesFlow = courseRepository.observeCourses()
        .catch { emit(emptyList()) }

    val uiState: StateFlow<ListUiState> = combine(
        assignmentsFlow,
        coursesFlow,
        filters,
        feedback,
        selectedIdFlow,
    ) { loadResult, courses, filter, fb, selectedId ->
        when (loadResult) {
            AssignmentsLoadResult.Loading -> ListUiState(
                isLoading = true,
                isRefreshing = fb.isRefreshing,
                courses = courses,
                query = filter.query,
                selectedCourseId = filter.courseId,
                statusFilter = filter.status,
                sortOrder = filter.sortOrder,
                selectedAssignmentId = selectedId,
                message = fb.message,
            )
            is AssignmentsLoadResult.Error -> ListUiState(
                isLoading = false,
                isRefreshing = fb.isRefreshing,
                courses = courses,
                query = filter.query,
                selectedCourseId = filter.courseId,
                statusFilter = filter.status,
                sortOrder = filter.sortOrder,
                selectedAssignmentId = selectedId,
                loadErrorRes = loadResult.errorRes,
                message = fb.message,
            )
            is AssignmentsLoadResult.Success -> {
                val allItems = loadResult.items
                val filteredItems = filterAssignments(
                    list = allItems,
                    query = filter.query,
                    courseId = filter.courseId,
                    status = filter.status,
                    sortOrder = filter.sortOrder,
                )
                val selectedAssignment = selectedId?.let { targetId ->
                    allItems.firstOrNull { it.id == targetId }
                }
                if (selectedId != null && selectedAssignment == null) {
                    savedStateHandle[SELECTED_ASSIGNMENT_ID_KEY] = null
                }
                ListUiState(
                    isLoading = false,
                    isRefreshing = fb.isRefreshing,
                    items = filteredItems,
                    courses = courses,
                    totalCount = allItems.size,
                    remainingCount = allItems.count { !it.completed },
                    query = filter.query,
                    selectedCourseId = filter.courseId,
                    statusFilter = filter.status,
                    sortOrder = filter.sortOrder,
                    selectedAssignmentId = selectedAssignment?.id,
                    selectedAssignment = selectedAssignment,
                    canModifySelected = selectedAssignment?.let { canModify(it, courses) } ?: false,
                    loadErrorRes = null,
                    message = fb.message,
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListUiState(
            isLoading = true,
            selectedAssignmentId = savedStateHandle[SELECTED_ASSIGNMENT_ID_KEY],
        ),
    )

    fun onSelectAssignment(id: String?) {
        savedStateHandle[SELECTED_ASSIGNMENT_ID_KEY] = id
    }

    fun onQueryChange(value: String) {
        filters.update { it.copy(query = value) }
    }

    fun onCourseFilterChange(courseId: String?) {
        filters.update { it.copy(courseId = courseId) }
    }

    fun onStatusFilterChange(status: StatusFilter) {
        filters.update { it.copy(status = status) }
    }

    fun onSortOrderChange(sortOrder: SortOrder) {
        filters.update { it.copy(sortOrder = sortOrder) }
    }

    fun onClearFilters() {
        filters.update {
            it.copy(
                query = "",
                courseId = null,
                status = StatusFilter.ALL,
            )
        }
    }

    fun onToggleDone(id: String, done: Boolean) {
        viewModelScope.launch {
            try {
                assignmentRepository.setCompleted(id, done)
                pendingRetryAction = null
                val textRes = if (done) R.string.assignment_msg_done else R.string.assignment_msg_undone
                feedback.update {
                    it.copy(message = UiMessage(textRes = textRes, retryable = false))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingRetryAction = RetryableAction.ToggleDone(id, done)
                feedback.update {
                    it.copy(message = UiMessage(textRes = R.string.assignment_err_toggle, retryable = true))
                }
            }
        }
    }

    fun onDeleteAssignment(id: String) {
        viewModelScope.launch {
            try {
                assignmentRepository.delete(id)
                if (savedStateHandle.get<String?>(SELECTED_ASSIGNMENT_ID_KEY) == id) {
                    savedStateHandle[SELECTED_ASSIGNMENT_ID_KEY] = null
                }
                pendingRetryAction = null
                feedback.update {
                    it.copy(message = UiMessage(textRes = R.string.assignment_msg_deleted, retryable = false))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingRetryAction = RetryableAction.Delete(id)
                feedback.update {
                    it.copy(message = UiMessage(textRes = R.string.assignment_err_delete, retryable = true))
                }
            }
        }
    }

    fun onRefresh() {
        if (feedback.value.isRefreshing) return
        feedback.update { it.copy(isRefreshing = true, message = null) }
        viewModelScope.launch {
            try {
                assignmentRepository.refresh()
                courseRepository.refresh()
                pendingRetryAction = null
                feedback.update { it.copy(isRefreshing = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingRetryAction = RetryableAction.Refresh
                feedback.update {
                    it.copy(
                        isRefreshing = false,
                        message = UiMessage(textRes = R.string.assignment_err_refresh, retryable = true),
                    )
                }
            }
        }
    }

    fun onRetryLoad() {
        reloadTrigger.update { it + 1 }
    }

    fun onRetryMessageAction() {
        val action = pendingRetryAction ?: return
        pendingRetryAction = null
        when (action) {
            RetryableAction.Refresh -> onRefresh()
            is RetryableAction.ToggleDone -> onToggleDone(action.id, action.done)
            is RetryableAction.Delete -> onDeleteAssignment(action.id)
        }
    }

    fun onMessageShown() {
        feedback.update { it.copy(message = null) }
    }

    companion object {
        const val SELECTED_ASSIGNMENT_ID_KEY = "selected_assignment_id"

        /** Kiểm tra quyền sửa/xoá bài tập dựa trên danh sách lớp hiện có. */
        fun canModify(assignment: Assignment, courses: List<Course>): Boolean =
            assignment.courseId == null ||
                courses.any { it.id == assignment.courseId && it.isOwner }
    }
}
