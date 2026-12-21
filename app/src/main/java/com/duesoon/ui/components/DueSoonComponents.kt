package com.duesoon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.ui.theme.DueSoonTheme

/** Shared app bar with an optional back action and caller-provided actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueSoonTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    showBrandMark: Boolean = false,
    modifier: Modifier = Modifier,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    TopAppBar(
        modifier = modifier,
        title = { Text(title) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            } else if (showBrandMark) {
                Icon(
                    painter = painterResource(R.drawable.ic_duesoon_mark),
                    contentDescription = null,
                    tint = Color.Unspecified,
                )
            }
        },
        actions = actions,
    )
}

/** Empty content with an optional action. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Centered progress indicator for screen loading states. */
@Composable
fun LoadingBox(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        if (contentDescription != null) {
            Text(contentDescription, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Error content with an optional retry action. */
@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = stringResource(R.string.action_retry),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(message, color = MaterialTheme.colorScheme.error)
        if (onRetry != null) {
            Button(onClick = onRetry) { Text(retryLabel) }
        }
    }
}

/** Confirmation dialog that delegates the decision to its caller. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmLabel: String = stringResource(R.string.action_confirm),
    dismissLabel: String = stringResource(R.string.action_back),
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissLabel) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun SharedComponentsLightPreview() {
    DueSoonTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DueSoonTopBar(title = "Bài tập")
            EmptyState(title = "Chưa có bài tập", message = "Thêm bài tập đầu tiên của bạn.")
            LoadingBox(contentDescription = "Đang tải")
            ErrorState(message = "Không thể tải dữ liệu", onRetry = {})
        }
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun SharedComponentsDarkPreview() {
    DueSoonTheme(darkTheme = true) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DueSoonTopBar(title = "Lớp học", onBack = {})
            EmptyState(title = "Chưa có lớp", message = "Tham gia một lớp để bắt đầu.")
            LoadingBox(contentDescription = "Đang tải")
            ErrorState(message = "Có lỗi xảy ra", onRetry = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfirmDialogLightPreview() {
    DueSoonTheme {
        ConfirmDialog(
            title = "Xóa bài tập?",
            text = "Bạn có chắc muốn xóa bài tập này không?",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun ConfirmDialogDarkPreview() {
    DueSoonTheme(darkTheme = true) {
        ConfirmDialog(
            title = "Đăng xuất?",
            text = "Bạn có thể đăng nhập lại sau.",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
