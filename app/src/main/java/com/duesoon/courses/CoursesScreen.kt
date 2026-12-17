package com.duesoon.courses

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
 * Route của màn hình "Lớp học" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Bảo – tuần 3): CourseViewModel dùng CourseRepository; danh sách lớp (badge owner); FAB menu
 * "Tạo lớp" / "Tham gia lớp"; CreateCourseDialog (sao chép + chia sẻ join code);
 * JoinCourseDialog (6 ký tự, tự in hoa); xử lý 404 / 409 bằng Snackbar.
 * Thử với FakeCourseRepository: mã "DSA123" tham gia được, "SE2026" -> 409, mã khác -> 404.
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: CoursesViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [CoursesScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun CoursesRoute(onCourseClick: (String) -> Unit) {
    CoursesScreen(onCourseClick = onCourseClick)
}

/** Screen stateless của "Lớp học". Owner: Bảo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(onCourseClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Lớp học") },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Lớp học",
            owner = "Bảo",
            todo = "CourseViewModel dùng CourseRepository; danh sách lớp (badge owner); FAB menu \"Tạo lớp\" / \"Tham gia lớp\"; CreateCourseDialog (sao chép + chia sẻ join code); JoinCourseDialog (6 ký tự, tự in hoa); xử lý 404 / 409 bằng Snackbar",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Mở lớp c1 → CourseDetail") { onCourseClick("c1") },
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CoursesScreenPreview() {
    DueSoonTheme {
        CoursesScreen(onCourseClick = { })
    }
}
