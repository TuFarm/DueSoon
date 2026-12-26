package com.duesoon.editor

import com.duesoon.data.model.Assignment
import com.duesoon.data.model.Course
import com.duesoon.data.repo.CourseRepository
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.data.repo.FakeCourseRepository
import com.duesoon.navigation.Editor
import com.duesoon.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.Instant
import java.util.UUID

/** Test luồng thêm/sửa bằng Fake Repository; không cần API thật. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val deadline = Instant.parse("2027-01-01T01:00:00Z")

    @Test fun `invalid form never saves`() = runTest {
        val repository = FakeAssignmentRepository()
        val before = repository.observeAssignments().first()
        val vm = EditorViewModel(Editor(), repository, FakeCourseRepository())
        vm.onSave()

        assertNotNull(vm.uiState.value.validation.titleError)
        assertNotNull(vm.uiState.value.validation.dueAtError)
        assertFalse(vm.uiState.value.saved)
        assertEquals(before, repository.observeAssignments().first())
    }

    @Test fun `create makes a UUID and saves a personal item`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(), repository, FakeCourseRepository())
        vm.onTitleChange("  Kotlin Lab  ")
        vm.onDueAtChange(deadline)
        vm.onNoteChange("Nộp trước giờ học")
        vm.onSave()

        val item = repository.observeAssignments().first().single { it.title == "Kotlin Lab" }
        assertEquals(item.id, UUID.fromString(item.id).toString())
        assertEquals(deadline, item.dueAt)
        assertEquals("Nộp trước giờ học", item.note)
        assertNull(item.courseId)
        assertTrue(vm.uiState.value.saved)
    }

    @Test fun `edit keeps the id and completed status`() = runTest {
        val repository = FakeAssignmentRepository()
        val original = repository.observeAssignment("a5").first()!!
        val vm = EditorViewModel(Editor(assignmentId = original.id), repository, FakeCourseRepository())
        assertEquals(original.title, vm.uiState.value.title)
        assertEquals(original.dueAt, vm.uiState.value.dueAt)
        vm.onTitleChange("Bài đã cập nhật")
        vm.onSave()

        val updated = repository.observeAssignment(original.id).first()!!
        assertTrue(updated.completed)
        assertEquals(original.id, updated.id)
        assertEquals("Bài đã cập nhật", updated.title)
    }

    @Test fun `course owner route locks class and saves to that class`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(courseId = "c1"), repository, FakeCourseRepository())
        assertTrue(vm.uiState.value.courseLocked)
        vm.onCourseChange(null)
        assertEquals("c1", vm.uiState.value.courseId)
        vm.onTitleChange("Bài chung")
        vm.onDueAtChange(deadline)
        vm.onSave()

        assertEquals("c1", repository.observeAssignments().first().single { it.title == "Bài chung" }.courseId)
        assertTrue(vm.uiState.value.saved)
    }

    @Test fun `non-owner cannot post a class assignment`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(courseId = "c2"), repository, FakeCourseRepository())
        assertNotNull(vm.uiState.value.loadError)
        vm.onSave()
        assertFalse(vm.uiState.value.saved)
    }

    @Test fun `failed save preserves input and retry uses the same UUID`() = runTest {
        val backing = FakeAssignmentRepository()
        val repository = FailOnceRepository(backing)
        val vm = EditorViewModel(Editor(), repository, FakeCourseRepository())
        vm.onTitleChange("Bản nháp")
        vm.onNoteChange("Ghi chú")
        vm.onDueAtChange(deadline)
        vm.onSave()

        assertNotNull(vm.uiState.value.message)
        assertEquals("Bản nháp", vm.uiState.value.title)
        assertEquals("Ghi chú", vm.uiState.value.note)
        assertEquals(deadline, vm.uiState.value.dueAt)
        assertFalse(vm.uiState.value.isSaving)
        assertFalse(vm.uiState.value.saved)

        vm.onMessageShown()
        vm.onSave()
        assertTrue(vm.uiState.value.saved)
        assertEquals(2, repository.attempts.size)
        assertEquals(repository.attempts[0].id, repository.attempts[1].id)
        assertEquals(1, backing.observeAssignments().first().count { it.title == "Bản nháp" })
    }

    @Test fun `personal assignment cannot be moved into an owned class when editing`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(assignmentId = "a2"), repository, FakeCourseRepository())
        assertTrue(vm.uiState.value.courseLocked)
        assertNull(vm.uiState.value.courseId)

        vm.onCourseChange("c1")
        vm.onTitleChange("Đổi tiêu đề bài cá nhân")
        vm.onSave()

        assertTrue(vm.uiState.value.saved)
        assertNull(repository.observeAssignment("a2").first()!!.courseId)
    }

    @Test fun `new assignment may select an owned class but not a joined class`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(), repository, FakeCourseRepository())

        assertFalse(vm.uiState.value.courseLocked)
        vm.onCourseChange("c2")
        assertNull(vm.uiState.value.courseId)
        vm.onCourseChange("c1")
        vm.onTitleChange("Bài của lớp")
        vm.onDueAtChange(deadline)
        vm.onSave()

        val saved = repository.observeAssignments().first().single { it.title == "Bài của lớp" }
        assertEquals("c1", saved.courseId)
        assertEquals("Mobile App Development", saved.courseName)
    }

    @Test fun `save rechecks ownership if course access changed during editing`() = runTest {
        val repository = FakeAssignmentRepository()
        val courses = FakeCourseRepository()
        val state = MutableStateFlow<List<Course>>(courses.observeCourses().first())
        val changingCourses = object : CourseRepository by courses {
            override fun observeCourses() = state
        }
        val vm = EditorViewModel(Editor(courseId = "c1"), repository, changingCourses)
        vm.onTitleChange("Bản nháp lớp")
        vm.onDueAtChange(deadline)
        state.value = state.value.map { if (it.id == "c1") it.copy(isOwner = false) else it }
        vm.onSave()

        assertFalse(vm.uiState.value.saved)
        assertNotNull(vm.uiState.value.message)
        assertEquals("Bản nháp lớp", vm.uiState.value.title)
        assertFalse(repository.observeAssignments().first().any { it.title == "Bản nháp lớp" })
    }

    @Test fun `editing overdue assignment shows warning without blocking save`() = runTest {
        val repository = FakeAssignmentRepository()
        val vm = EditorViewModel(Editor(assignmentId = "a2"), repository, FakeCourseRepository())
        assertNotNull(vm.uiState.value.validation.dueAtWarning)
        assertTrue(vm.uiState.value.validation.isValid)
        vm.onSave()
        assertTrue(vm.uiState.value.saved)
    }

    private class FailOnceRepository(private val backing: AssignmentRepository) :
        AssignmentRepository by backing {
        val attempts = mutableListOf<Assignment>()
        override suspend fun save(assignment: Assignment) {
            attempts.add(assignment)
            if (attempts.size == 1) throw IllegalStateException("Simulated save failure")
            backing.save(assignment)
        }
    }
}
