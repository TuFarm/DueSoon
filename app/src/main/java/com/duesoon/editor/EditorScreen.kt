package com.duesoon.editor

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
 * Route của màn hình "Thêm / sửa bài tập" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Đăng – tuần 2–3): EditorViewModel đọc `savedStateHandle.toRoute<Editor>()` để lấy
 * assignmentId (chế độ sửa) và courseId (bài của lớp). Trường: tiêu đề, môn
 * (ExposedDropdownMenuBox), hạn nộp (DatePicker + TimePicker Material 3), ghi chú.
 * Kiểm tra bằng AssignmentValidator; lưu lỗi thì giữ nguyên dữ liệu và hiện Snackbar "Thử lại".
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: EditorViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [EditorScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun EditorRoute(onDone: () -> Unit) {
    EditorScreen(onDone = onDone)
}

/** Screen stateless của "Thêm / sửa bài tập". Owner: Đăng. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Thêm / sửa bài tập") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Thêm / sửa bài tập",
            owner = "Đăng",
            todo = "Form tiêu đề, môn, hạn nộp (DatePicker + TimePicker), ghi chú; kiểm tra bằng AssignmentValidator; chế độ sửa qua assignmentId, bài của lớp qua courseId",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Lưu (tạm)", onDone),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenPreview() {
    DueSoonTheme {
        EditorScreen(onDone = {})
    }
}
