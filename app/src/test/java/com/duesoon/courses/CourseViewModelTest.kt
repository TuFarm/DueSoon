package com.duesoon.courses

import com.duesoon.data.repo.FakeCourseRepository
import com.duesoon.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CourseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun TestScope.observe(viewModel: CourseViewModel) =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

    @Test
    fun `join code not found shows a specific message`() = runTest {
        val viewModel = CourseViewModel(FakeCourseRepository())
        observe(viewModel)

        viewModel.onJoinCodeChange("XXXXXX")
        viewModel.onJoin()

        assertEquals(CourseMessage.CLASS_NOT_FOUND, viewModel.uiState.value.message)
    }

    @Test
    fun `joining an existing class shows already member message`() = runTest {
        val viewModel = CourseViewModel(FakeCourseRepository())
        observe(viewModel)

        viewModel.onJoinCodeChange("se2026")
        viewModel.onJoin()

        assertEquals(CourseMessage.ALREADY_MEMBER, viewModel.uiState.value.message)
    }

    @Test
    fun `joinable code is normalized and adds the class`() = runTest {
        val viewModel = CourseViewModel(FakeCourseRepository())
        observe(viewModel)

        viewModel.onJoinCodeChange(" dsa 123 ")
        viewModel.onJoin()

        assertTrue(viewModel.uiState.value.courses.any { it.joinCode == "DSA123" })
        assertEquals(CourseDialogState.NONE, viewModel.uiState.value.dialog)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `invalid join code is rejected before repository call`() = runTest {
        val viewModel = CourseViewModel(FakeCourseRepository())
        observe(viewModel)

        viewModel.onJoinCodeChange("BAD!")
        viewModel.onJoin()

        assertEquals(CourseMessage.INVALID_JOIN_CODE, viewModel.uiState.value.message)
    }
}
