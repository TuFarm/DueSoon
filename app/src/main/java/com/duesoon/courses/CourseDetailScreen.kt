package com.duesoon.courses

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.duesoon.R
import com.duesoon.ui.components.PlaceholderAction
import com.duesoon.ui.components.PlaceholderContent
import com.duesoon.ui.theme.DueSoonTheme

/**
 * Route của màn hình "Chi tiết lớp" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Bảo – tuần 4): hai tab (PrimaryTabRow) "Bài tập" và "Thành viên" (chỉ owner, tiến độ
 * bằng LinearProgressIndicator). Owner có FAB đăng bài -> Editor(courseId).
 * ViewModel đọc courseId bằng `savedStateHandle.toRoute<CourseDetail>()`.
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: CourseDetailViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [CourseDetailScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun CourseDetailRoute(onBack: () -> Unit, onPostAssignment: () -> Unit) {
    CourseDetailScreen(onBack = onBack, onPostAssignment = onPostAssignment)
}

/** Screen stateless của "Chi tiết lớp". Owner: Bảo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(onBack: () -> Unit, onPostAssignment: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết lớp") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Chi tiết lớp",
            owner = "Bảo",
            todo = "hai tab (PrimaryTabRow) \"Bài tập\" và \"Thành viên\" (chỉ owner, tiến độ bằng LinearProgressIndicator)",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Đăng bài cho lớp → Editor(courseId)", onPostAssignment),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CourseDetailScreenPreview() {
    DueSoonTheme {
        CourseDetailScreen(onBack = {}, onPostAssignment = {})
    }
}
