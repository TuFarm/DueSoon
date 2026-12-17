package com.duesoon.example

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.ui.theme.DueSoonTheme

/**
 * MẪU – tầng "Route": nối ViewModel với Screen.
 *
 * Quy tắc:
 * 1. Lấy ViewModel bằng `hiltViewModel()` – CHỈ ở Route, không bao giờ ở Screen.
 * 2. Thu state bằng `collectAsStateWithLifecycle()`.
 * 3. Callback điều hướng (onBack, onItemClick...) nhận từ AppNavHost và truyền tiếp xuống Screen.
 */
@Composable
fun ExampleRoute(
    onItemClick: (String) -> Unit,
    viewModel: ExampleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExampleScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onToggleDone = viewModel::onToggleDone,
        onItemClick = onItemClick,
        onMessageShown = viewModel::onMessageShown,
    )
}

/**
 * MẪU – tầng "Screen": STATELESS, chỉ nhận state + lambda.
 *
 * Quy tắc:
 * 1. Không gọi Repository, không giữ ViewModel -> xem được bằng @Preview và dễ test.
 * 2. Dùng Scaffold + SnackbarHost để báo lỗi/thông báo (không dùng Toast).
 * 3. Màu/chữ lấy từ MaterialTheme, không viết cứng mã màu.
 * 4. Danh sách dùng LazyColumn với `key` ổn định.
 * 5. Có đủ trạng thái loading / empty / có dữ liệu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExampleScreen(
    state: ExampleUiState,
    onQueryChange: (String) -> Unit,
    onToggleDone: (String, Boolean) -> Unit,
    onItemClick: (String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Hiện message một lần rồi báo ViewModel xoá.
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Còn ${state.remainingCount} bài") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Tìm bài tập") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            when {
                state.isLoading -> CircularProgressIndicator(
                    modifier = Modifier
                        .padding(32.dp)
                        .align(Alignment.CenterHorizontally),
                )
                state.items.isEmpty() -> Text(
                    text = "Không có bài tập nào",
                    modifier = Modifier
                        .padding(32.dp)
                        .align(Alignment.CenterHorizontally),
                )
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.items, key = { it.id }) { item ->
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = item.title,
                                    textDecoration = if (item.completed) TextDecoration.LineThrough else null,
                                )
                            },
                            supportingContent = { item.courseName?.let { Text(it) } },
                            trailingContent = {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = { onToggleDone(item.id, it) },
                                )
                            },
                            modifier = Modifier.clickable { onItemClick(item.id) },
                        )
                    }
                }
            }
        }
    }
}

// Preview: truyền state giả trực tiếp, không cần ViewModel. Nên có cả portrait và landscape.
@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun ExampleScreenPreview() {
    DueSoonTheme {
        ExampleScreen(
            state = ExampleUiState(
                isLoading = false,
                items = FakeAssignmentRepository.sampleAssignments(),
            ),
            onQueryChange = {},
            onToggleDone = { _, _ -> },
            onItemClick = {},
            onMessageShown = {},
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun ExampleScreenEmptyPreview() {
    DueSoonTheme {
        ExampleScreen(
            state = ExampleUiState(isLoading = false),
            onQueryChange = {},
            onToggleDone = { _, _ -> },
            onItemClick = {},
            onMessageShown = {},
        )
    }
}
