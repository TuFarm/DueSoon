package com.duesoon.courses

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duesoon.R
import com.duesoon.ui.components.glassPanel
import com.duesoon.ui.theme.DueSoonTheme
import dev.chrisbanes.haze.HazeState

internal const val CourseDialogOverlayAlpha = 0.5f

/** Lớp phủ mỏng giữ chữ, mã lớp và thông báo lỗi dễ đọc cả trên nền nhiều chi tiết. */
@Composable
private fun GlassCourseDialog(
    glassState: HazeState?,
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = AlertDialogDefaults.shape
    AlertDialog(
        modifier = Modifier.glassPanel(glassState, shape, colors.surfaceContainerHigh),
        shape = shape,
        containerColor = colors.surface.copy(alpha = CourseDialogOverlayAlpha),
        tonalElevation = 0.dp,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurface,
        onDismissRequest = onDismissRequest,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}

/** Vòng chờ vừa chiều cao chữ để nút không phình ra khi đang gửi. */
@Composable
private fun ButtonProgress() {
    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
}

/** Create-class form and the resulting join-code handoff dialog. */
@Composable
fun CreateCourseDialog(
    name: String,
    courseCode: String,
    joinCode: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onNameChange: (String) -> Unit,
    onCourseCodeChange: (String) -> Unit,
    onCreate: () -> Unit,
    onShare: (String) -> Unit,
    onCopied: () -> Unit,
    onDismiss: () -> Unit,
    glassState: HazeState? = null,
) {
    if (joinCode == null) {
        GlassCourseDialog(
            glassState = glassState,
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.courses_create_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.courses_name_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = courseCode,
                        onValueChange = onCourseCodeChange,
                        label = { Text(stringResource(R.string.courses_code_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    if (errorMessage != null) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = onCreate, enabled = !isLoading) {
                    if (isLoading) ButtonProgress()
                    else Text(stringResource(R.string.courses_create_button))
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_back)) } },
        )
    } else {
        val clipboard = LocalClipboardManager.current
        GlassCourseDialog(
            glassState = glassState,
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.courses_created_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.courses_created_message))
                    Text(
                        text = joinCode,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = 3.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(joinCode))
                    onCopied()
                }) { Text(stringResource(R.string.courses_copy_code)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onShare(joinCode) }) {
                        Text(stringResource(R.string.courses_share_code))
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_back)) }
                }
            },
        )
    }
}

/** Join-class form with a six-character code field. */
@Composable
fun JoinCourseDialog(
    joinCode: String,
    isLoading: Boolean,
    errorMessage: String?,
    onJoinCodeChange: (String) -> Unit,
    onJoin: () -> Unit,
    onDismiss: () -> Unit,
    glassState: HazeState? = null,
) {
    GlassCourseDialog(
        glassState = glassState,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.courses_join_title)) },
        text = {
            OutlinedTextField(
                value = joinCode,
                onValueChange = onJoinCodeChange,
                label = { Text(stringResource(R.string.courses_join_code_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { message -> ({ Text(message) }) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                ),
            )
        },
        confirmButton = {
            Button(onClick = onJoin, enabled = !isLoading) {
                if (isLoading) ButtonProgress()
                else Text(stringResource(R.string.courses_join_button))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_back)) } },
    )
}

@Preview(name = "Tạo lớp", showBackground = true)
@Preview(name = "Tạo lớp tối", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CreateCourseDialogPreview() = CourseDialogPreview(joinCode = null)

@Preview(name = "Mã lớp", showBackground = true)
@Preview(name = "Mã lớp tối", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CreatedCourseDialogPreview() = CourseDialogPreview(joinCode = "MAD26A")

@Composable
private fun CourseDialogPreview(joinCode: String?) {
    DueSoonTheme {
        CreateCourseDialog(
            name = "Mobile App Development",
            courseCode = "IT133IU",
            joinCode = joinCode,
            isLoading = false,
            errorMessage = null,
            onNameChange = {},
            onCourseCodeChange = {},
            onCreate = {},
            onShare = {},
            onCopied = {},
            onDismiss = {},
        )
    }
}

@Preview(name = "Tham gia", showBackground = true)
@Preview(name = "Tham gia tối", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun JoinCourseDialogPreview() {
    DueSoonTheme { JoinCourseDialog("DSA123", false, null, {}, {}, {}) }
}
