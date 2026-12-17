package com.duesoon.assignments

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.duesoon.ui.components.PlaceholderAction
import com.duesoon.ui.components.PlaceholderContent
import com.duesoon.ui.theme.DueSoonTheme

/**
 * Route của màn hình "Bài tập" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Khôi – tuần 2–4): ListViewModel combine repository + query + bộ lọc qua filterAssignments();
 * AssignmentCard, ô tìm kiếm, FilterChip, menu sắp xếp, PullToRefreshBox, FAB thêm bài;
 * ListDetailPaneScaffold cho landscape/tablet (danh sách trái, chi tiết phải).
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: AssignmentListViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [AssignmentListScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun AssignmentListRoute(onAddClick: () -> Unit, onEditClick: (String) -> Unit) {
    AssignmentListScreen(onAddClick = onAddClick, onEditClick = onEditClick)
}

/** Screen stateless của "Bài tập". Owner: Khôi. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentListScreen(onAddClick: () -> Unit, onEditClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Bài tập") },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Bài tập",
            owner = "Khôi",
            todo = "ListViewModel combine repository + query + bộ lọc qua filterAssignments(); AssignmentCard, ô tìm kiếm, FilterChip, menu sắp xếp, PullToRefreshBox, FAB thêm bài; ListDetailPaneScaffold cho landscape/tablet (danh sách trái, chi tiết phải)",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Thêm bài tập → Editor()", onAddClick),
                PlaceholderAction("Sửa bài a1 → Editor(assignmentId)") { onEditClick("a1") },
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AssignmentListScreenPreview() {
    DueSoonTheme {
        AssignmentListScreen(onAddClick = {}, onEditClick = { })
    }
}
