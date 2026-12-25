package com.duesoon.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.ui.theme.DueSoonTheme
import dev.chrisbanes.haze.HazeState

/** Giữ hàng đợi, thời lượng và thao tác của Material 3. Có thể dùng chung nguồn kính của màn hình. */
@Composable
fun GlassSnackbarHost(hostState: SnackbarHostState, state: HazeState? = null) {
    SnackbarHost(hostState) { data ->
        GlassSnackbar(
            message = data.visuals.message,
            actionLabel = data.visuals.actionLabel,
            withDismissAction = data.visuals.withDismissAction,
            onAction = data::performAction,
            onDismiss = data::dismiss,
            state = state,
        )
    }
}

@Composable
private fun GlassSnackbar(
    message: String,
    actionLabel: String?,
    withDismissAction: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    state: HazeState?,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    // Màn hình không có nguồn làm mờ thì lót màu đặc, nếu không chữ phía sau lẫn vào thông báo.
    val backing = if (state == null) Modifier.background(colors.onSurface, shape) else Modifier
    GlassSurface(
        modifier = Modifier.widthIn(max = 600.dp).padding(horizontal = 16.dp, vertical = 8.dp).then(backing),
        state = state,
        shape = shape,
        tint = colors.onSurface,
        contentColor = colors.surface,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            )
            // Tách hàng nút để thông báo dài và cỡ chữ lớn vẫn có đủ chiều rộng.
            if (actionLabel != null || withDismissAction) {
                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                    if (actionLabel != null) {
                        TextButton(onClick = onAction) {
                            Text(actionLabel, color = colors.primaryContainer)
                        }
                    }
                    if (withDismissAction) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_dismiss_snackbar),
                                tint = colors.surface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Sáng", showBackground = true)
@Preview(name = "Tối", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GlassSnackbarPreview() {
    DueSoonTheme {
        GlassSnackbar(
            message = "Không thể tải bài tập.",
            actionLabel = stringResource(R.string.action_retry),
            withDismissAction = true,
            onAction = {},
            onDismiss = {},
            state = null,
        )
    }
}
