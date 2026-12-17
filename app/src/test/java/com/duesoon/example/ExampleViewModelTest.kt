package com.duesoon.example

import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * MẪU unit test cho ViewModel. Đặt tên test bằng backtick mô tả hành vi.
 * Dùng Fake Repository (không cần Android, không cần mạng).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExampleViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createViewModel() = ExampleViewModel(FakeAssignmentRepository())

    @Test
    fun `search is case insensitive`() = runTest {
        val viewModel = createViewModel()
        // uiState dùng WhileSubscribed nên cần một collector để Flow chạy.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onQueryChange("LAB 3")

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("a1"), state.items.map { it.id })
    }

    @Test
    fun `toggling done updates item and shows message once`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.onToggleDone("a1", true)

        val state = viewModel.uiState.value
        assertTrue(state.items.first { it.id == "a1" }.completed)
        assertEquals("Đã đánh dấu hoàn thành", state.message)

        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.message)
    }
}
