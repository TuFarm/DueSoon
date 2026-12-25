package com.duesoon.assignments

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.ui.components.GlassSurface
import com.duesoon.ui.theme.DueSoonTheme

/**
 * Ô tìm kiếm bài tập stateless theo tiêu đề, kèm nút xoá nhanh khi có nội dung.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val focus = LocalFocusManager.current
    val focused by interactions.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val focusRing = if (focused) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
    GlassSurface(
        modifier = modifier.fillMaxWidth().then(focusRing),
        shape = CircleShape,
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            interactionSource = interactions,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedPlaceholderColor = colors.onSurface,
                unfocusedPlaceholderColor = colors.onSurface,
                focusedLeadingIconColor = colors.primary,
            ),
            placeholder = {
                Text(
                    text = stringResource(R.string.assignment_search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.assignment_clear_search),
                        )
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SearchFieldPreview() {
    DueSoonTheme {
        SearchField(
            query = "Compose",
            onQueryChange = {},
        )
    }
}
