package com.duesoon.auth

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
 * Route của màn hình "Đăng ký" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Toàn – tuần 3): form email, tên hiển thị, mật khẩu (>= 6 ký tự), dùng chung AuthViewModel
 * hoặc RegisterViewModel; hiện lỗi 409 (email đã tồn tại) bằng Snackbar.
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: RegisterViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [RegisterScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun RegisterRoute(onRegistered: () -> Unit, onBack: () -> Unit) {
    RegisterScreen(onRegistered = onRegistered, onBack = onBack)
}

/** Screen stateless của "Đăng ký". Owner: Toàn. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(onRegistered: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Đăng ký") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Đăng ký",
            owner = "Toàn",
            todo = "form email, tên hiển thị, mật khẩu (>= 6 ký tự), dùng chung AuthViewModel hoặc RegisterViewModel; hiện lỗi 409 (email đã tồn tại) bằng Snackbar",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Đăng ký (tạm)", onRegistered),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterScreenPreview() {
    DueSoonTheme {
        RegisterScreen(onRegistered = {}, onBack = {})
    }
}
