package com.duesoon.editor

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.data.model.Course
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.theme.DueSoonTheme
import java.time.Instant

/** Kết nối form với ViewModel; giữ callback của AppNavHost. */
@Composable
fun EditorRoute(onDone: () -> Unit, viewModel: EditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    EditorScreen(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onCourseChange = viewModel::onCourseChange,
        onDueAtChange = viewModel::onDueAtChange,
        onNoteChange = viewModel::onNoteChange,
        onSave = viewModel::onSave,
        onBack = onDone,
        onRetryLoad = viewModel::load,
        onMessageShown = viewModel::onMessageShown,
    )
}

/** Form Compose có hai cột trên màn hình rộng, cuộn được ở cả hai hướng. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    onTitleChange: (String) -> Unit,
    onCourseChange: (String?) -> Unit,
    onDueAtChange: (Instant) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    onRetryLoad: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val enabled = !state.isSaving
    LaunchedEffect(state.message) {
        state.message?.let { message ->
            val result = snackbar.showSnackbar(message, actionLabel = "Thử lại", withDismissAction = true)
            onMessageShown()
            if (result == SnackbarResult.ActionPerformed) onSave()
        }
    }
    LaunchedEffect(state.loadError) {
        state.loadError?.let {
            if (snackbar.showSnackbar(it, actionLabel = "Thử lại") == SnackbarResult.ActionPerformed) onRetryLoad()
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "Sửa bài tập" else "Thêm bài tập") },
                navigationIcon = { IconButton(onClick = onBack, enabled = enabled) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                } },
            )
        },
        snackbarHost = { GlassSnackbarHost(snackbar) },
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.loadError != null -> Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(state.loadError, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = onRetryLoad) { Text("Thử lại") }
                }
                else -> {
                    val wide = maxWidth >= 600.dp ||
                        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(16.dp).imePadding(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val mainFields: @Composable () -> Unit = {
                            OutlinedTextField(
                                value = state.title,
                                onValueChange = onTitleChange,
                                label = { Text("Tiêu đề *") },
                                singleLine = true,
                                enabled = enabled,
                                isError = state.validation.titleError != null,
                                supportingText = { Text(state.validation.titleError ?: "${AssignmentValidator.titleLength(state.title)}/100") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            CourseField(state, onCourseChange, enabled)
                        }
                        val details: @Composable () -> Unit = {
                            DueDateField(state.dueAt, onDueAtChange, state.validation.dueAtError,
                                state.validation.dueAtWarning, enabled)
                            OutlinedTextField(
                                value = state.note,
                                onValueChange = onNoteChange,
                                label = { Text("Ghi chú") },
                                minLines = 3,
                                enabled = enabled,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (wide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { mainFields() }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { details() }
                            }
                        } else {
                            mainFields()
                            details()
                        }
                        Button(
                            onClick = onSave,
                            enabled = enabled && !state.saved,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Đang lưu")
                            } else Text("Lưu bài tập")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseField(state: EditorUiState, onCourseChange: (String?) -> Unit, enabled: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val canChange = enabled && !state.courseLocked
    ExposedDropdownMenuBox(expanded = expanded && canChange, onExpandedChange = {
        if (canChange) expanded = it
    }) {
        OutlinedTextField(
            value = state.courseName ?: "Bài tập cá nhân",
            onValueChange = {},
            readOnly = true,
            enabled = canChange,
            label = { Text("Môn / lớp") },
            supportingText = if (state.isEditing) {
                { Text("Không thể đổi môn/lớp của bài đã tạo") }
            } else null,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && canChange) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = canChange).fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded && canChange, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Bài tập cá nhân") }, onClick = {
                expanded = false
                onCourseChange(null)
            })
            state.courses.forEach { course ->
                DropdownMenuItem(text = { Text("${course.code} – ${course.name}") }, onClick = {
                    expanded = false
                    onCourseChange(course.id)
                })
            }
        }
    }
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun EditorScreenPreview() {
    DueSoonTheme {
        EditorScreen(
            state = EditorUiState(isLoading = false, title = "Lab 4", dueAt = Instant.parse("2026-12-24T10:00:00Z"),
                courses = listOf(Course("c1", "Mobile App Development", "IT133IU", "MAD26A", true))),
            onTitleChange = {}, onCourseChange = {}, onDueAtChange = {}, onNoteChange = {},
            onSave = {}, onBack = {}, onRetryLoad = {}, onMessageShown = {},
        )
    }
}
