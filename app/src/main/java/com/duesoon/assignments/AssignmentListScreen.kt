package com.duesoon.assignments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.ui.components.DueSoonTopBar
import com.duesoon.ui.components.EmptyState
import com.duesoon.ui.components.LoadingBox
import com.duesoon.ui.theme.DueSoonTheme
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Collects assignment-list state and forwards UI actions to the ViewModel. */
@Composable
fun AssignmentListRoute(
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    viewModel: ListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AssignmentListScreen(
        state = state,
        onAddClick = onAddClick,
        onEditClick = onEditClick,
        onQueryChange = viewModel::onQueryChange,
        onCourseSelected = viewModel::onCourseSelected,
        onStatusSelected = viewModel::onStatusSelected,
        onToggleDone = viewModel::onToggleDone,
        onRefresh = viewModel::onRefresh,
    )
}

/** Main assignment list with search, filters, completion controls, and clear due-date hierarchy. */
@Composable
fun AssignmentListScreen(
    state: ListUiState,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onCourseSelected: (String?) -> Unit,
    onStatusSelected: (StatusFilter) -> Unit,
    onToggleDone: (Assignment) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val remainingCount = state.allAssignments.count { !it.completed }
    val nextAssignment = state.assignments.firstOrNull { !it.completed }
    val otherAssignments = state.assignments.filterNot { it.id == nextAssignment?.id }

    Scaffold(
        modifier = modifier,
        topBar = {
            DueSoonTopBar(
                title = stringResource(R.string.assignment_app_title),
                showBrandMark = true,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.assignment_action_refresh),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.assignment_action_add)) },
                shape = CircleShape,
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            LoadingBox(modifier = Modifier.padding(innerPadding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(innerPadding),
                contentPadding = PaddingValues(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "heading") {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = stringResource(R.string.assignment_screen_title),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.assignment_remaining_count, remainingCount),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "search") {
                    AssignmentSearchField(query = state.query, onQueryChange = onQueryChange)
                }

                item(key = "status_filters") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.statusFilter == filter,
                                onClick = { onStatusSelected(filter) },
                                label = {
                                    Text(
                                        when (filter) {
                                            StatusFilter.ALL -> stringResource(R.string.assignment_filter_all)
                                            StatusFilter.INCOMPLETE -> stringResource(R.string.assignment_filter_incomplete)
                                            StatusFilter.COMPLETED -> stringResource(R.string.assignment_filter_completed)
                                        },
                                    )
                                },
                            )
                        }
                    }
                }

                if (state.courses.isNotEmpty()) {
                    item(key = "course_filters") {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = state.courseId == null,
                                onClick = { onCourseSelected(null) },
                                label = { Text(stringResource(R.string.assignment_filter_all_courses)) },
                            )
                            state.courses.forEach { (courseId, courseName) ->
                                FilterChip(
                                    selected = state.courseId == courseId,
                                    onClick = { onCourseSelected(courseId) },
                                    label = { Text(courseName) },
                                )
                            }
                        }
                    }
                }

                if (state.assignments.isEmpty()) {
                    item(key = "empty") {
                        val hasAnyAssignments = state.allAssignments.isNotEmpty()
                        EmptyState(
                            title = stringResource(
                                if (hasAnyAssignments) R.string.assignment_no_results_title
                                else R.string.assignment_empty_title,
                            ),
                            message = stringResource(
                                if (hasAnyAssignments) R.string.assignment_no_results_message
                                else R.string.assignment_empty_message,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            actionLabel = if (hasAnyAssignments) null else stringResource(R.string.assignment_action_add),
                            onAction = if (hasAnyAssignments) null else onAddClick,
                        )
                    }
                } else {
                    if (nextAssignment != null) {
                        item(key = "next_due") {
                            FeaturedAssignmentCard(
                                assignment = nextAssignment,
                                onToggleDone = { onToggleDone(nextAssignment) },
                                onClick = { onEditClick(nextAssignment.id) },
                            )
                        }
                    }
                    if (otherAssignments.isNotEmpty()) {
                        item(key = "section_title") {
                            Text(
                                text = stringResource(R.string.assignment_section_due),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(otherAssignments, key = { it.id }) { assignment ->
                            AssignmentCard(
                                assignment = assignment,
                                onToggleDone = { onToggleDone(assignment) },
                                onClick = { onEditClick(assignment.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedAssignmentCard(
    assignment: Assignment,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.assignment_next_due),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = assignment.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Checkbox(checked = assignment.completed, onCheckedChange = { onToggleDone() })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = assignment.courseName ?: stringResource(R.string.assignment_course_personal),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Surface(color = MaterialTheme.colorScheme.surface, shape = CircleShape) {
                    Text(
                        text = stringResource(R.string.assignment_due_at, formatDueDate(assignment.dueAt)),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun AssignmentSearchField(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp)),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.assignment_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            focusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun AssignmentCard(
    assignment: Assignment,
    onToggleDone: () -> Unit,
    onClick: () -> Unit,
) {
    val now = rememberNow()
    val dueWithinDay = !assignment.completed &&
        !assignment.dueAt.isBefore(now) && Duration.between(now, assignment.dueAt) <= Duration.ofHours(24)
    val overdue = !assignment.completed && assignment.dueAt.isBefore(now)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = assignment.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (assignment.completed) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (assignment.completed) TextDecoration.LineThrough else TextDecoration.None,
                    )
                    Text(
                        text = assignment.courseName ?: stringResource(R.string.assignment_course_personal),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Checkbox(checked = assignment.completed, onCheckedChange = { onToggleDone() })
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val badgeText = when {
                    assignment.completed -> stringResource(R.string.assignment_due_completed)
                    overdue -> stringResource(R.string.assignment_due_overdue, formatDueDate(assignment.dueAt))
                    dueWithinDay -> stringResource(R.string.assignment_due_within_day, formatDueDate(assignment.dueAt))
                    else -> stringResource(R.string.assignment_due_at, formatDueDate(assignment.dueAt))
                }
                val badgeColor = if (assignment.completed) MaterialTheme.colorScheme.tertiaryContainer
                else MaterialTheme.colorScheme.primaryContainer
                val badgeInk = if (assignment.completed) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
                Surface(
                    color = badgeColor,
                    contentColor = badgeInk,
                    shape = CircleShape,
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (assignment.note.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = assignment.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun formatDueDate(instant: Instant): String =
    DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.forLanguageTag("vi-VN"))
        .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        .format(instant)

@Composable
private fun rememberNow(): Instant = androidx.compose.runtime.remember { Instant.now() }

@Preview(showBackground = true)
@Composable
private fun AssignmentListScreenPreview() {
    DueSoonTheme {
        AssignmentListScreen(
            state = ListUiState(
                assignments = com.duesoon.data.repo.FakeAssignmentRepository.sampleAssignments(),
                allAssignments = com.duesoon.data.repo.FakeAssignmentRepository.sampleAssignments(),
                courses = listOf("c1" to "IT133IU"),
                isLoading = false,
            ),
            onAddClick = {},
            onEditClick = {},
            onQueryChange = {},
            onCourseSelected = {},
            onStatusSelected = {},
            onToggleDone = {},
            onRefresh = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun AssignmentListScreenLandscapePreview() {
    DueSoonTheme(darkTheme = true) {
        AssignmentListScreen(
            state = ListUiState(isLoading = false),
            onAddClick = {},
            onEditClick = {},
            onQueryChange = {},
            onCourseSelected = {},
            onStatusSelected = {},
            onToggleDone = {},
            onRefresh = {},
        )
    }
}
