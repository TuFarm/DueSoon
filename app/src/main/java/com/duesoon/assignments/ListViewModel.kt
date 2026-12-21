package com.duesoon.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.data.model.Assignment
import com.duesoon.data.repo.AssignmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the assignment list and its active filters. */
data class ListUiState(
    val assignments: List<Assignment> = emptyList(),
    val allAssignments: List<Assignment> = emptyList(),
    val courses: List<Pair<String, String>> = emptyList(),
    val query: String = "",
    val courseId: String? = null,
    val statusFilter: StatusFilter = StatusFilter.INCOMPLETE,
    val isLoading: Boolean = true,
)

/** Holds assignment-list filters and forwards user actions to the repository. */
@HiltViewModel
class ListViewModel @Inject constructor(
    private val repository: AssignmentRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val courseId = MutableStateFlow<String?>(null)
    private val statusFilter = MutableStateFlow(StatusFilter.INCOMPLETE)

    val uiState = combine(
        repository.observeAssignments(),
        query,
        courseId,
        statusFilter,
    ) { assignments, search, selectedCourseId, selectedStatus ->
        ListUiState(
            assignments = filterAssignments(assignments, search, selectedCourseId, selectedStatus),
            allAssignments = assignments,
            courses = assignments.mapNotNull { assignment ->
                assignment.courseId?.let { id -> assignment.courseName?.let { name -> id to name } }
            }.distinctBy { it.first }.sortedBy { it.second },
            query = search,
            courseId = selectedCourseId,
            statusFilter = selectedStatus,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCourseSelected(value: String?) {
        courseId.value = value
    }

    fun onStatusSelected(value: StatusFilter) {
        statusFilter.value = value
    }

    fun onToggleDone(assignment: Assignment) {
        viewModelScope.launch {
            repository.setCompleted(assignment.id, !assignment.completed)
        }
    }

    fun onRefresh() {
        viewModelScope.launch { repository.refresh() }
    }
}
