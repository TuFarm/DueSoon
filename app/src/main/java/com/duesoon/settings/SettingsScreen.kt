package com.duesoon.settings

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
 * Route của màn hình "Cài đặt" – PLACEHOLDER do boilerplate tạo.
 *
 * TODO(Đăng – tuần 3): SettingsViewModel + SettingsRepository (DataStore): Switch bật/tắt nhắc,
 * chọn giờ nhắc (TimePicker), nút đăng xuất có ConfirmDialog. Bật nhắc -> xin quyền
 * POST_NOTIFICATIONS (Android 13+) và lập lịch lại ReminderWorker.
 *
 * Làm theo mẫu trong package `example`: thêm `viewModel: SettingsViewModel = hiltViewModel()`,
 * thu `uiState` bằng `collectAsStateWithLifecycle()` rồi truyền xuống [SettingsScreen].
 * GIỮ NGUYÊN tên hàm và các tham số callback vì AppNavHost đang gọi.
 */
@Composable
fun SettingsRoute(onLoggedOut: () -> Unit) {
    SettingsScreen(onLoggedOut = onLoggedOut)
}

/** Screen stateless của "Cài đặt". Owner: Đăng. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onLoggedOut: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Cài đặt") },
            )
        },
    ) { innerPadding ->
        PlaceholderContent(
            title = "Cài đặt",
            owner = "Đăng",
            todo = "SettingsViewModel + SettingsRepository (DataStore): Switch bật/tắt nhắc, chọn giờ nhắc (TimePicker), nút đăng xuất có ConfirmDialog",
            modifier = Modifier.padding(innerPadding),
            actions = listOf(
                PlaceholderAction("Đăng xuất (tạm)", onLoggedOut),
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    DueSoonTheme {
        SettingsScreen(onLoggedOut = {})
    }
}
