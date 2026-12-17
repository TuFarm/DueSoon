package com.duesoon.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.data.repo.AssignmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * MẪU – ViewModel của một màn hình.
 *
 * Quy tắc:
 * 1. `@HiltViewModel` + `@Inject constructor`, nhận Repository qua INTERFACE (không phải Fake/Impl).
 * 2. Công khai đúng một `StateFlow<XxxUiState>` tên `uiState`.
 * 3. State nội bộ dùng `MutableStateFlow` private; ghép lại bằng `combine` + `stateIn`.
 * 4. Mỗi hành động người dùng là một hàm `onXxx(...)`. Composable chỉ gọi các hàm này.
 * 5. Việc bất đồng bộ chạy trong `viewModelScope.launch`.
 * 6. Không import gì từ `androidx.compose.*` trong ViewModel.
 */
@HiltViewModel
class ExampleViewModel @Inject constructor(
    private val repository: AssignmentRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExampleUiState> = combine(
        repository.observeAssignments(),
        query,
        message,
    ) { items, q, msg ->
        ExampleUiState(
            isLoading = false,
            query = q,
            items = items.filter { it.title.contains(q.trim(), ignoreCase = true) },
            message = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExampleUiState(isLoading = true),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onToggleDone(id: String, done: Boolean) {
        viewModelScope.launch {
            repository.setCompleted(id, done)
            message.value = if (done) "Đã đánh dấu hoàn thành" else "Đã bỏ đánh dấu"
        }
    }

    fun onMessageShown() {
        message.value = null
    }
}
