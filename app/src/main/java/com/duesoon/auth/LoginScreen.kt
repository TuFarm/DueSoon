package com.duesoon.auth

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
 * Route của màn hình "Đăng nhập" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Toàn – tuần 3): AuthViewModel + LoginUiState (email, password, passwordVisible, isLoading,
 * emailError, passwordError, message); OutlinedTextField có isError + supportingText;
 * kiểm tra input trước khi gọi API; Column có verticalScroll để chạy được khi xoay ngang.
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: LoginViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [LoginScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun LoginRoute(onLoggedIn: () -> Unit, onRegisterClick: () -> Unit) {
    LoginScreen(onLoggedIn = onLoggedIn, onRegisterClick = onRegisterClick)
}

/** Screen stateless của "Đăng nhập". Owner: Toàn. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(onLoggedIn: () -> Unit, onRegisterClick: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Đăng nhập") },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Đăng nhập",
            owner = "Toàn",
            todo = "AuthViewModel + LoginUiState (email, password, passwordVisible, isLoading, emailError, passwordError, message); OutlinedTextField có isError + supportingText; kiểm tra input trước khi gọi API; Column có verticalScroll để chạy được khi xoay ngang",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Đăng nhập (tạm)", onLoggedIn),
                PlaceholderAction("Chưa có tài khoản? Đăng ký", onRegisterClick),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    DueSoonTheme {
        LoginScreen(onLoggedIn = {}, onRegisterClick = {})
    }
}
