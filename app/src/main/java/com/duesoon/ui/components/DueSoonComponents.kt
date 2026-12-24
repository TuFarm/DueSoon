package com.duesoon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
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
                    // Same inset as the assignment list, so the mark stays put when switching tabs.
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
        },
        actions = actions,
    )
}

/** Fills the screen body and centres short status content; scrolls when landscape is too short. */
@Composable
private fun CenteredState(
    modifier: Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        content = content,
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
    CenteredState(modifier) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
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
    CenteredState(modifier) {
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
    CenteredState(modifier) {
        Text(message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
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

/** The states fill their parent, so previews that stack them need a fixed height. */
private val PreviewStateSize = Modifier.height(150.dp)

@Preview(showBackground = true)
@Composable
private fun SharedComponentsLightPreview() {
    DueSoonTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DueSoonTopBar(title = "Bài tập")
            EmptyState(title = "Chưa có bài tập", message = "Thêm bài tập đầu tiên của bạn.", modifier = PreviewStateSize)
            LoadingBox(modifier = PreviewStateSize, contentDescription = "Đang tải")
            ErrorState(message = "Không thể tải dữ liệu", modifier = PreviewStateSize, onRetry = {})
        }
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun SharedComponentsDarkPreview() {
    DueSoonTheme(darkTheme = true) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DueSoonTopBar(title = "Lớp học", onBack = {})
            EmptyState(title = "Chưa có lớp", message = "Tham gia một lớp để bắt đầu.", modifier = PreviewStateSize)
            LoadingBox(modifier = PreviewStateSize, contentDescription = "Đang tải")
            ErrorState(message = "Có lỗi xảy ra", modifier = PreviewStateSize, onRetry = {})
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
