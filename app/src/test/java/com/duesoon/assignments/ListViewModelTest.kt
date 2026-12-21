package com.duesoon.assignments

import androidx.lifecycle.SavedStateHandle
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.data.repo.FakeCourseRepository
import com.duesoon.testutil.MainDispatcherRule
import com.duesoon.ui.components.UiMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel(
        assignmentRepo: AssignmentRepository = FakeAssignmentRepository(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = ListViewModel(
        assignmentRepository = assignmentRepo,
        courseRepository = FakeCourseRepository(),
        savedStateHandle = savedStateHandle,
    )

    @Test
    fun `filtering updates visible items while remainingCount keeps total incomplete workload`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val totalIncomplete = viewModel.uiState.value.remainingCount
        assertEquals(5, totalIncomplete)

        viewModel.onQueryChange("compose")
        viewModel.onCourseFilterChange("c1")
        viewModel.onStatusFilterChange(StatusFilter.INCOMPLETE)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("a1"), state.items.map { it.id })
        assertEquals(5, state.remainingCount)

        viewModel.onClearFilters()
        assertEquals(6, viewModel.uiState.value.items.size)
    }

    @Test
    fun `sortOrder switches between ascending and descending deadlines`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val ascIds = viewModel.uiState.value.items.map { it.id }
        viewModel.onSortOrderChange(SortOrder.DUE_DESC)
        val descIds = viewModel.uiState.value.items.map { it.id }

        assertEquals(ascIds.reversed(), descIds)
    }

    @Test
    fun `restored SavedStateHandle selection stays open in detail pane even when filtered out`() = runTest {
        val savedState = SavedStateHandle(
            mapOf(ListViewModel.SELECTED_ASSIGNMENT_ID_KEY to "a1"),
        )
        val viewModel = createViewModel(savedStateHandle = savedState)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertEquals("a1", viewModel.uiState.value.selectedAssignmentId)
        assertTrue(viewModel.uiState.value.canModifySelected)

        viewModel.onStatusFilterChange(StatusFilter.INCOMPLETE)
        viewModel.onToggleDone("a1", true)

        val state = viewModel.uiState.value
        assertFalse(state.items.any { it.id == "a1" })
        assertEquals("a1", state.selectedAssignmentId)
        assertNotNull(state.selectedAssignment)
        assertTrue(state.selectedAssignment!!.completed)
        assertEquals(4, state.remainingCount)
        assertEquals(UiMessage(R.string.assignment_msg_done, retryable = false), state.message)

        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `deleting selected assignment clears selection and canModify checks course ownership`() = runTest {
        val repo = FakeAssignmentRepository()
        repo.save(
            Assignment(
                id = "member-item",
                title = "SE Task",
                dueAt = Instant.parse("2026-12-25T00:00:00Z"),
                courseId = "c2",
                courseName = "IT076IU",
            ),
        )
        val viewModel = createViewModel(assignmentRepo = repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onSelectAssignment("member-item")
        assertFalse(viewModel.uiState.value.canModifySelected)

        viewModel.onSelectAssignment("a1")
        assertTrue(viewModel.uiState.value.canModifySelected)

        viewModel.onDeleteAssignment("a1")

        val stateAfter = viewModel.uiState.value
        assertNull(stateAfter.selectedAssignmentId)
        assertNull(stateAfter.selectedAssignment)
        assertEquals(UiMessage(R.string.assignment_msg_deleted, retryable = false), stateAfter.message)
    }

    @Test
    fun `failed refresh exposes retryable UiMessage and retry succeeds`() = runTest {
        var shouldFail = true
        var refreshCalls = 0
        val delegate = FakeAssignmentRepository()
        val flakyRepo = object : AssignmentRepository by delegate {
            override fun observeAssignments(): Flow<List<Assignment>> = delegate.observeAssignments()
            override suspend fun refresh() {
                refreshCalls++
                if (shouldFail) error("Network unavailable")
            }
        }
        val viewModel = createViewModel(flakyRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onRefresh()

        val errorState = viewModel.uiState.value
        assertFalse(errorState.isRefreshing)
        assertEquals(UiMessage(R.string.assignment_err_refresh, retryable = true), errorState.message)
        assertEquals(1, refreshCalls)

        shouldFail = false
        viewModel.onRetryMessageAction()

        val recoveredState = viewModel.uiState.value
        assertFalse(recoveredState.isRefreshing)
        assertNull(recoveredState.message)
        assertEquals(2, refreshCalls)
    }
}
