package com.duesoon.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.BuildConfig
import com.duesoon.editor.AssignmentTimeDialog
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.theme.DueSoonTheme
import java.util.Locale

/** Quyền Android thuộc Route, trạng thái và nghiệp vụ thuộc ViewModel. */
@Composable
fun SettingsRoute(
    onLoggedOut: () -> Unit,
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.onRemindersEnabled(true) else viewModel.onPermissionDenied()
    }
    LaunchedEffect(state.loggedOut) {
        if (state.loggedOut) {
            viewModel.onLogoutHandled()
            onLoggedOut()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    SettingsScreen(
        state = state,
        darkTheme = darkTheme,
        onDarkThemeChange = onDarkThemeChange,
        onToggle = { enabled ->
            if (!enabled) viewModel.onRemindersEnabled(false)
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) viewModel.onPermissionDenied()
            else viewModel.onRemindersEnabled(true)
        },
        onTimeChange = viewModel::onTimeChange,
        onLogout = viewModel::onLogout,
        onRetry = viewModel::load,
        onRetryUpdate = viewModel::onRetryUpdate,
        onMessageShown = viewModel::onMessageShown,
        onOpenNotificationSettings = {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        },
        onTestReminder = viewModel::onTestReminder,
        showTestButton = BuildConfig.DEBUG,
    )
}

/** UI Compose Material 3; không đọc DataStore hoặc thực hiện tác vụ nền trong Screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onToggle: (Boolean) -> Unit,
    onTimeChange: (Int, Int) -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onRetryUpdate: () -> Unit,
    onMessageShown: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onTestReminder: () -> Unit,
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    showTestButton: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showTime by rememberSaveable { mutableStateOf(false) }
    var showLogout by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val enabled = !state.isSaving
    LaunchedEffect(state.message) {
        state.message?.let {
            val result = snackbar.showSnackbar(it,
                actionLabel = when {
                    state.openSystemSettingsAction -> "Cài đặt"
                    state.retryAvailable -> "Thử lại"
                    else -> null
                },
                withDismissAction = true)
            onMessageShown()
            if (result == SnackbarResult.ActionPerformed) {
                if (state.openSystemSettingsAction) onOpenNotificationSettings()
                else if (state.retryAvailable) onRetryUpdate()
            }
        }
    }
    LaunchedEffect(state.loadError) {
        state.loadError?.let {
            if (snackbar.showSnackbar(it, actionLabel = "Thử lại") == SnackbarResult.ActionPerformed) onRetry()
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Cài đặt") }) },
        snackbarHost = { GlassSnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.loadError != null -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.loadError, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("Thử lại") }
                    TextButton(onClick = { showLogout = true }, enabled = enabled) { Text("Đăng xuất") }
                }
                else -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(com.duesoon.R.string.settings_appearance_title),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Card(Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text(stringResource(com.duesoon.R.string.settings_dark_mode_title)) },
                            supportingContent = { Text(stringResource(com.duesoon.R.string.settings_dark_mode_summary)) },
                            trailingContent = { Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange) },
                        )
                    }
                    Text("Thông báo", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Card(Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text("Nhắc hạn nộp") },
                            supportingContent = { Text("Bài chưa hoàn thành trong 24 giờ tới") },
                            leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null) },
                            trailingContent = { Switch(checked = state.settings.remindersEnabled,
                                onCheckedChange = onToggle, enabled = enabled) },
                        )
                        HorizontalDivider()
                        ListItem(
                            modifier = Modifier.clickable(enabled = enabled) { showTime = true },
                            headlineContent = { Text("Giờ nhắc hằng ngày") },
                            supportingContent = { Text("Giờ Việt Nam · Có thể trễ do hệ thống") },
                            leadingContent = { Icon(Icons.Default.Schedule, contentDescription = null) },
                            trailingContent = { Text(String.format(Locale.ROOT, "%02d:%02d",
                                state.settings.hour, state.settings.minute)) },
                        )
                    }
                    if (showTestButton) OutlinedButton(
                        onClick = onTestReminder,
                        enabled = enabled && state.settings.remindersEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Kiểm tra thông báo ngay") }
                    Text("Tài khoản", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(
                        onClick = { showLogout = true },
                        enabled = enabled,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Đăng xuất") }
                    if (state.isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
    }
    if (showTime) AssignmentTimeDialog(
        title = "Giờ nhắc hằng ngày",
        hour = state.settings.hour, minute = state.settings.minute,
        onDismiss = { showTime = false },
        onConfirm = { h, m -> showTime = false; onTimeChange(h, m) },
    )
    if (showLogout) AlertDialog(
        onDismissRequest = { showLogout = false },
        title = { Text("Đăng xuất?") },
        text = { Text("Bạn sẽ trở về màn hình đăng nhập và lịch nhắc sẽ được tắt.") },
        confirmButton = { TextButton(onClick = { showLogout = false; onLogout() }) { Text("Đăng xuất") } },
        dismissButton = { TextButton(onClick = { showLogout = false }) { Text("Hủy") } },
    )
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun SettingsScreenPreview() {
    DueSoonTheme {
        SettingsScreen(SettingsUiState(settings = ReminderSettings(true, 8, 30), isLoading = false),
            onToggle = {}, onTimeChange = { _, _ -> }, onLogout = {}, onRetry = {}, onRetryUpdate = {},
            onMessageShown = {}, onOpenNotificationSettings = {}, onTestReminder = {}, showTestButton = true)
    }
}
