package com.duesoon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.ui.theme.DueSoonTheme

/** Một nút điều hướng tạm hiển thị trong [PlaceholderContent]. */
data class PlaceholderAction(val label: String, val onClick: () -> Unit)

/**
 * Nội dung tạm cho màn hình chưa làm. Chỉ dùng trong giai đoạn boilerplate:
 * khi owner làm xong màn hình thật thì xoá lời gọi tới composable này.
 *
 * @param title tên màn hình.
 * @param owner người phụ trách.
 * @param todo mô tả ngắn việc cần làm.
 * @param actions các nút để thử điều hướng.
 */
@Composable
fun PlaceholderContent(
    title: String,
    owner: String,
    todo: String,
    modifier: Modifier = Modifier,
    actions: List<PlaceholderAction> = emptyList(),
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Owner: $owner",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = todo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        actions.forEach { action ->
            OutlinedButton(onClick = action.onClick) { Text(action.label) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlaceholderContentPreview() {
    DueSoonTheme {
        PlaceholderContent(
            title = "Màn hình mẫu",
            owner = "Bảo",
            todo = "Mô tả việc cần làm",
            actions = listOf(PlaceholderAction("Đi tiếp") {}),
        )
    }
}
