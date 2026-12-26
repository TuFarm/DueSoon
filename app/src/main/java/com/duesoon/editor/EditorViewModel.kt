package com.duesoon.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.duesoon.data.model.Assignment
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.CourseRepository
import com.duesoon.navigation.Editor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** Nạp bản ghi khi sửa, kiểm tra form và lưu offline qua Repository. */
@HiltViewModel
class EditorViewModel internal constructor(
    private val args: Editor,
    private val assignments: AssignmentRepository,
    private val courses: CourseRepository,
) : ViewModel() {
    // Hilt đi qua constructor này; unit test truyền Editor trực tiếp để không cần Android.
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        assignments: AssignmentRepository,
        courses: CourseRepository,
    ) : this(savedStateHandle.toRoute<Editor>(), assignments, courses)

    private val id = args.assignmentId ?: UUID.randomUUID().toString()
    private var original: Assignment? = null
    private val _uiState = MutableStateFlow(EditorUiState(
        isEditing = args.assignmentId != null,
        courseId = args.courseId,
        courseLocked = args.courseId != null || args.assignmentId != null,
    ))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val allCourses = courses.observeCourses().first()
                val existing = args.assignmentId?.let { assignments.observeAssignment(it).first() }
                if (args.assignmentId != null && existing == null) {
                    _uiState.update { it.copy(isLoading = false, loadError = "Không tìm thấy bài tập") }
                    return@launch
                }
                val selectedId = if (existing != null) existing.courseId else args.courseId
                if (selectedId != null && allCourses.none { it.id == selectedId && it.isOwner }) {
                    _uiState.update { it.copy(isLoading = false, loadError = "Chỉ chủ lớp được tạo hoặc sửa bài tập của lớp") }
                    return@launch
                }
                original = existing
                _uiState.update {
                    it.copy(
                        title = existing?.title.orEmpty(),
                        note = existing?.note.orEmpty(),
                        dueAt = existing?.dueAt,
                        courseId = selectedId,
                        courseName = selectedId?.let { courseId ->
                            allCourses.find { c -> c.id == courseId }?.name ?: existing?.courseName
                        },
                        courses = allCourses.filter { c -> c.isOwner },
                        // API không cho thay đổi courseId của bất kỳ bài đã tồn tại.
                        courseLocked = args.courseId != null || existing != null,
                        validation = AssignmentValidator.validate(
                            existing?.title.orEmpty(), existing?.dueAt, Instant.now(),
                        ).let { ValidationResult(dueAtWarning = it.dueAtWarning) },
                        isLoading = false,
                        loadError = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = "Không thể tải dữ liệu. Vui lòng thử lại.") }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update {
        it.copy(title = value, validation = it.validation.copy(titleError = null))
    }

    fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

    fun onCourseChange(value: String?) = _uiState.update { state ->
        if (state.courseLocked || (value != null && state.courses.none { it.id == value })) state
        else state.copy(courseId = value, courseName = state.courses.find { it.id == value }?.name)
    }

    fun onDueAtChange(value: Instant) = _uiState.update {
        it.copy(dueAt = value, validation = it.validation.copy(
            dueAtError = null,
            dueAtWarning = AssignmentValidator.validate(it.title, value, Instant.now()).dueAtWarning,
        ))
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    fun onSave() {
        val state = _uiState.value
        if (state.isLoading || state.isSaving || state.saved || state.loadError != null) return
        val now = Instant.now()
        val validation = AssignmentValidator.validate(state.title, state.dueAt, now)
        _uiState.update { it.copy(validation = validation) }
        val dueAt = state.dueAt ?: return
        if (!validation.isValid) return

        _uiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            try {
                // Giữ nguyên trạng thái hoàn thành, kể cả nếu được cập nhật khi đang sửa.
                val latest = if (original != null) assignments.observeAssignment(id).first()
                    ?: error("Assignment no longer exists") else null
                // Kiểm tra hợp đồng API ngay trước khi ghi Room, kể cả khi có cập nhật nền.
                if (latest != null && latest.courseId != state.courseId) {
                    error("Assignment course cannot change")
                }
                val selectedCourse = state.courseId?.let { courseId ->
                    courses.observeCourses().first().firstOrNull { it.id == courseId && it.isOwner }
                        ?: error("Course owner required")
                }
                assignments.save(Assignment(
                    id = id,
                    title = state.title.trim(),
                    note = state.note.trim(),
                    dueAt = dueAt,
                    courseId = state.courseId,
                    courseName = selectedCourse?.name,
                    completed = latest?.completed ?: false,
                    updatedAt = Instant.now(),
                ))
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Không xóa dữ liệu nhập; người dùng có thể lưu lại cùng UUID.
                _uiState.update { it.copy(isSaving = false, message = "Không thể lưu bài tập. Vui lòng thử lại.") }
            }
        }
    }
}
