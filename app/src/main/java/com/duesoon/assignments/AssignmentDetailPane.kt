package com.duesoon.assignments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.theme.DueSoonTheme
import java.time.Duration
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FullDetailDeadlineFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT)

/**
 * Khung chi tiết bài tập stateless dùng trong `ListDetailPaneScaffold`.
 *
 * - Khi [assignment] là `null`: hiển thị trạng thái chờ người dùng chọn bài tập (landscape/tablet).
 * - Khi [assignment] khác `null`: hiển thị đầy đủ môn học, tiêu đề, hạn nộp, trạng thái hoàn thành,
 *   ghi chú và nút sửa/xoá (ẩn sửa/xoá nếu là bài của lớp chung mà người dùng không phải lớp trưởng).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentDetailPane(
    assignment: Assignment?,
    canModify: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleDone: (String, Boolean) -> Unit,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    now: Instant = Instant.now(),
) {
    if (assignment == null) {
        Scaffold(
            modifier = modifier,
            snackbarHost = {
                if (snackbarHostState != null) {
                    GlassSnackbarHost(snackbarHostState)
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.assignment_select_prompt_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.assignment_select_prompt_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    var showDeleteConfirm by rememberSaveable(assignment.id) { mutableStateOf(false) }

    val dueInfo = remember(assignment.dueAt, assignment.completed, now) {
        resolveDueDisplay(
            dueAt = assignment.dueAt,
            completed = assignment.completed,
            now = now,
        )
    }
    val fullDeadline = remember(assignment.dueAt) {
        assignment.dueAt
            .atZone(AssignmentDisplayZone)
            .format(FullDetailDeadlineFormatter)
    }
    val dueSummary = when (val countdown = dueInfo.countdown) {
        DueCountdown.Completed -> stringResource(R.string.assignment_completed_at, fullDeadline)
        DueCountdown.Overdue -> stringResource(R.string.assignment_overdue_at, fullDeadline)
        is DueCountdown.InMinutes -> stringResource(
            R.string.assignment_due_in_minutes,
            countdown.minutes,
            fullDeadline,
        )
        is DueCountdown.InHours -> stringResource(
            R.string.assignment_due_in_hours,
            countdown.hours,
            fullDeadline,
        )
        is DueCountdown.InDays -> stringResource(
            R.string.assignment_due_in_days,
            countdown.days,
            fullDeadline,
        )
    }
    val dueColor = when (dueInfo.urgency) {
        DueUrgency.OVERDUE -> MaterialTheme.colorScheme.error
        DueUrgency.DUE_SOON -> MaterialTheme.colorScheme.tertiary
        DueUrgency.NORMAL -> MaterialTheme.colorScheme.onSurface
        DueUrgency.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val courseLabel = assignment.courseName
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: stringResource(R.string.assignment_personal)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.assignment_detail_title)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
                    if (canModify) {
                        IconButton(onClick = { onEditClick(assignment.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.assignment_edit),
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.assignment_delete),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                GlassSnackbarHost(snackbarHostState)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = courseLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = assignment.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (assignment.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (assignment.completed) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                )
            }

            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDone(assignment.id, !assignment.completed) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = assignment.completed,
                        onCheckedChange = { checked -> onToggleDone(assignment.id, checked) },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (assignment.completed) {
                                R.string.assignment_status_completed
                            } else {
                                R.string.assignment_status_incomplete
                            },
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.assignment_deadline_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = dueSummary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = dueColor,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.assignment_note_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                val hasNote = assignment.note.isNotBlank()
                Text(
                    text = if (hasNote) {
                        assignment.note
                    } else {
                        stringResource(R.string.assignment_no_note)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (hasNote) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            if (canModify) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onEditClick(assignment.id) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.assignment_edit))
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(stringResource(R.string.assignment_delete))
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.assignment_shared_readonly_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.assignment_delete_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.assignment_delete_confirm_body,
                        assignment.title,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteClick(assignment.id)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.assignment_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.assignment_cancel))
                }
            },
        )
    }
}

private val PreviewDetailNow: Instant = Instant.parse("2026-12-21T03:00:00Z")

@Preview(name = "Detail – Editable", showBackground = true)
@Preview(name = "Detail – Editable Landscape", showBackground = true, widthDp = 500, heightDp = 360)
@Composable
private fun AssignmentDetailPaneEditablePreview() {
    DueSoonTheme {
        AssignmentDetailPane(
            assignment = Assignment(
                id = "a1",
                title = "Lab 3 – Jetpack Compose",
                note = "Nộp file ZIP kèm ảnh chụp màn hình dọc và ngang trên Blackboard.",
                dueAt = PreviewDetailNow.plus(Duration.ofHours(10)),
                courseId = "c1",
                courseName = "IT133IU",
            ),
            canModify = true,
            showBackButton = true,
            onBack = {},
            onToggleDone = { _, _ -> },
            onEditClick = {},
            onDeleteClick = {},
            now = PreviewDetailNow,
        )
    }
}

@Preview(name = "Detail – Class Member Read-Only", showBackground = true)
@Composable
private fun AssignmentDetailPaneReadOnlyPreview() {
    DueSoonTheme {
        AssignmentDetailPane(
            assignment = Assignment(
                id = "a7",
                title = "SRS Document Review",
                note = "Đọc kỹ mục Use Case trước buổi học.",
                dueAt = PreviewDetailNow.plus(Duration.ofDays(2)),
                courseId = "c2",
                courseName = "IT076IU",
            ),
            canModify = false,
            showBackButton = false,
            onBack = {},
            onToggleDone = { _, _ -> },
            onEditClick = {},
            onDeleteClick = {},
            now = PreviewDetailNow,
        )
    }
}

@Preview(name = "Detail – Empty Selection", showBackground = true)
@Composable
private fun AssignmentDetailPaneEmptyPreview() {
    DueSoonTheme {
        AssignmentDetailPane(
            assignment = null,
            canModify = false,
            showBackButton = false,
            onBack = {},
            onToggleDone = { _, _ -> },
            onEditClick = {},
            onDeleteClick = {},
            now = PreviewDetailNow,
        )
    }
}
