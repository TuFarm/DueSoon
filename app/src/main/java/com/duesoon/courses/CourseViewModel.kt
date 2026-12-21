package com.duesoon.courses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.data.model.Course
import com.duesoon.data.repo.CourseRepository
import com.duesoon.data.remote.NetworkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Dialog currently shown on the classes screen. */
enum class CourseDialogState {
    NONE,
    CREATE,
    JOIN,
    CREATED,
}

/** User-facing outcomes for shared-class actions. */
enum class CourseMessage {
    INVALID_DETAILS,
    INVALID_JOIN_CODE,
    CLASS_NOT_FOUND,
    ALREADY_MEMBER,
    NETWORK_ERROR,
    LOAD_ERROR,
}

/** State used by the classes screen. */
data class CoursesUiState(
    val courses: List<Course> = emptyList(),
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val dialog: CourseDialogState = CourseDialogState.NONE,
    val name: String = "",
    val code: String = "",
    val joinCode: String = "",
    val createdCourse: Course? = null,
    val message: CourseMessage? = null,
)

/** Manages class creation, joining, and screen messages. */
@HiltViewModel
class CourseViewModel @Inject constructor(
    private val repository: CourseRepository,
) : ViewModel() {
    private val controls = MutableStateFlow(CoursesUiState())

    val uiState = combine(repository.observeCourses(), controls) { courses, current ->
        current.copy(courses = courses, isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CoursesUiState())

    fun onCreateDialog() {
        controls.update { it.copy(dialog = CourseDialogState.CREATE, message = null, createdCourse = null) }
    }

    fun onJoinDialog() {
        controls.update { it.copy(dialog = CourseDialogState.JOIN, message = null, joinCode = "") }
    }

    fun onDismissDialog() {
        controls.update {
            it.copy(
                dialog = CourseDialogState.NONE,
                isSubmitting = false,
                message = null,
                createdCourse = null,
            )
        }
    }

    fun onNameChange(value: String) {
        controls.update { it.copy(name = value) }
    }

    fun onCodeChange(value: String) {
        controls.update { it.copy(code = value) }
    }

    fun onJoinCodeChange(value: String) {
        controls.update { it.copy(joinCode = normalizeJoinCode(value), message = null) }
    }

    fun onCreate() {
        val current = controls.value
        val name = current.name.trim()
        val code = current.code.trim()
        if (name.isEmpty() || code.isEmpty()) {
            controls.update { it.copy(message = CourseMessage.INVALID_DETAILS) }
            return
        }
        controls.update { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (val result = repository.createCourse(name, code)) {
                is NetworkResult.Success -> controls.update {
                    it.copy(
                        dialog = CourseDialogState.CREATED,
                        createdCourse = result.data,
                        isSubmitting = false,
                        message = null,
                    )
                }
                else -> controls.update { it.copy(isSubmitting = false, message = CourseMessage.NETWORK_ERROR) }
            }
        }
    }

    fun onJoin() {
        val code = normalizeJoinCode(controls.value.joinCode)
        if (!isValidJoinCode(code)) {
            controls.update { it.copy(message = CourseMessage.INVALID_JOIN_CODE) }
            return
        }
        controls.update { it.copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            when (val result = repository.joinCourse(code)) {
                is NetworkResult.Success -> controls.update {
                    it.copy(dialog = CourseDialogState.NONE, joinCode = "", isSubmitting = false, message = null)
                }
                is NetworkResult.HttpError -> controls.update {
                    it.copy(
                        isSubmitting = false,
                        message = when (result.code) {
                            404 -> CourseMessage.CLASS_NOT_FOUND
                            409 -> CourseMessage.ALREADY_MEMBER
                            else -> CourseMessage.NETWORK_ERROR
                        },
                    )
                }
                else -> controls.update { it.copy(isSubmitting = false, message = CourseMessage.NETWORK_ERROR) }
            }
        }
    }

    fun onMessageShown() {
        controls.update { it.copy(message = null) }
    }

    fun onRefresh() {
        viewModelScope.launch { repository.refresh() }
    }
}
