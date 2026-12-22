package com.duesoon.courses

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.duesoon.data.model.Assignment
import com.duesoon.data.model.Course
import com.duesoon.data.model.CourseMember
import com.duesoon.data.remote.NetworkResult
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.CourseRepository
import com.duesoon.navigation.CourseDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tabs available in a shared class. */
enum class CourseDetailTab {
    ASSIGNMENTS,
    MEMBERS,
}

/** State for a shared-class detail screen. */
data class CourseDetailUiState(
    val course: Course? = null,
    val assignments: List<Assignment> = emptyList(),
    val members: List<CourseMember> = emptyList(),
    val selectedTab: CourseDetailTab = CourseDetailTab.ASSIGNMENTS,
    val isLoading: Boolean = true,
    val isMembersLoading: Boolean = false,
    val message: CourseMessage? = null,
)

/** Loads class assignments and owner-only member progress. */
@HiltViewModel
class CourseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val courseRepository: CourseRepository,
    assignmentRepository: AssignmentRepository,
) : ViewModel() {
    private val courseId = savedStateHandle.toRoute<CourseDetail>().courseId
    private val selectedTab = MutableStateFlow(CourseDetailTab.ASSIGNMENTS)
    private val members = MutableStateFlow<List<CourseMember>>(emptyList())
    private val membersLoading = MutableStateFlow(false)
    private val message = MutableStateFlow<CourseMessage?>(null)
    private var membersLoaded = false

    private val membersState = combine(members, membersLoading, message) { items, loading, currentMessage ->
        MembersState(items, loading, currentMessage)
    }

    val uiState = combine(
        courseRepository.observeCourses(),
        assignmentRepository.observeAssignments(),
        selectedTab,
        membersState,
    ) { courses, assignments, tab, memberState ->
        val course = courses.firstOrNull { it.id == courseId }
        CourseDetailUiState(
            course = course,
            assignments = assignments.filter { it.courseId == courseId }.sortedBy { it.dueAt },
            members = memberState.items,
            selectedTab = tab,
            isLoading = false,
            isMembersLoading = memberState.loading,
            message = memberState.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseDetailUiState())

    fun onTabSelected(tab: CourseDetailTab) {
        selectedTab.value = tab
        if (tab == CourseDetailTab.MEMBERS && !membersLoaded) {
            loadMembers()
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    fun onRefresh() {
        viewModelScope.launch {
            courseRepository.refresh()
            if (selectedTab.value == CourseDetailTab.MEMBERS && uiState.value.course?.isOwner == true) {
                membersLoaded = false
                loadMembers()
            }
        }
    }

    private fun loadMembers() {
        if (membersLoading.value) return
        membersLoaded = true
        membersLoading.value = true
        viewModelScope.launch {
            when (val result = courseRepository.getMembers(courseId)) {
                is NetworkResult.Success -> {
                    members.value = result.data
                    message.value = null
                }
                is NetworkResult.HttpError -> message.value = CourseMessage.LOAD_ERROR
                else -> message.value = CourseMessage.NETWORK_ERROR
            }
            membersLoading.value = false
        }
    }

    private data class MembersState(
        val items: List<CourseMember>,
        val loading: Boolean,
        val message: CourseMessage?,
    )
}
