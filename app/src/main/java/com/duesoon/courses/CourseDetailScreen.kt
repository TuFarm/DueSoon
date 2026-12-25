package com.duesoon.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.R
import com.duesoon.data.model.Assignment
import com.duesoon.data.model.Course
import com.duesoon.data.model.CourseMember
import com.duesoon.ui.components.DueSoonTopBar
import com.duesoon.ui.components.EmptyState
import com.duesoon.ui.components.ErrorState
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.components.LoadingBox
import com.duesoon.ui.theme.DueSoonTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/** Collects detail state while navigation actions remain owned by the app graph. */
@Composable
fun CourseDetailRoute(
    onBack: () -> Unit,
    onPostAssignment: () -> Unit,
    viewModel: CourseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CourseDetailScreen(
        state = state,
        onBack = onBack,
        onPostAssignment = onPostAssignment,
        onTabSelected = viewModel::onTabSelected,
        onMessageShown = viewModel::onMessageShown,
        onRefresh = viewModel::onRefresh,
    )
}

/** Shared-class detail with assignment and owner-only member progress tabs. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailScreen(
    state: CourseDetailUiState,
    onBack: () -> Unit,
    onPostAssignment: () -> Unit,
    onTabSelected: (CourseDetailTab) -> Unit,
    onMessageShown: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message?.let { courseDetailMessage(it) }
    val showMembers = state.course?.isOwner == true

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DueSoonTopBar(
                title = state.course?.name ?: stringResource(R.string.courses_detail_title),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.assignment_action_refresh))
                    }
                },
            )
        },
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (state.course?.isOwner == true) {
                ExtendedFloatingActionButton(
                    onClick = onPostAssignment,
                    icon = { Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null) },
                    text = { Text(stringResource(R.string.courses_post_assignment)) },
                    shape = CircleShape,
                )
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> LoadingBox(modifier = Modifier.padding(innerPadding))
            state.course == null -> ErrorState(
                message = stringResource(R.string.courses_network_error),
                modifier = Modifier.padding(innerPadding),
                onRetry = onRefresh,
            )
            else -> Column(modifier = Modifier.padding(innerPadding)) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(state.course.code, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (state.course.isOwner) {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = stringResource(R.string.courses_owner_badge),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                PrimaryTabRow(
                    selectedTabIndex = if (state.selectedTab == CourseDetailTab.ASSIGNMENTS) 0 else 1,
                    containerColor = Color.Transparent,
                ) {
                    Tab(
                        selected = state.selectedTab == CourseDetailTab.ASSIGNMENTS,
                        onClick = { onTabSelected(CourseDetailTab.ASSIGNMENTS) },
                        text = { Text(stringResource(R.string.courses_tab_assignments)) },
                    )
                    if (showMembers) {
                        Tab(
                            selected = state.selectedTab == CourseDetailTab.MEMBERS,
                            onClick = { onTabSelected(CourseDetailTab.MEMBERS) },
                            text = { Text(stringResource(R.string.courses_tab_members)) },
                        )
                    }
                }

                if (state.selectedTab == CourseDetailTab.MEMBERS && showMembers) {
                    MemberProgressList(
                        members = state.members,
                        isLoading = state.isMembersLoading,
                        modifier = Modifier.weight(1f),
                    )
                } else if (state.assignments.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.courses_tab_assignments),
                        message = stringResource(R.string.courses_empty_assignments),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.assignments, key = { it.id }) { assignment ->
                            CourseAssignmentCard(assignment)
                        }
                    }
                }
            }
        }
    }
}

/** Displays owner-only completion counts and progress bars. */
@Composable
fun MemberProgressList(
    members: List<CourseMember>,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    when {
        isLoading -> LoadingBox(modifier = modifier)
        members.isEmpty() -> EmptyState(
            title = stringResource(R.string.courses_tab_members),
            message = stringResource(R.string.courses_empty_members),
            modifier = modifier,
        )
        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(members, key = { it.userId }) { member ->
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(member.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = stringResource(
                                if (member.isOwner) R.string.courses_member_owner else R.string.courses_member,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (member.totalCount == 0) 0f
                            else (member.completedCount.toFloat() / member.totalCount).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.courses_progress, member.completedCount, member.totalCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseAssignmentCard(assignment: Assignment) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = assignment.title,
                style = MaterialTheme.typography.titleLarge,
                textDecoration = if (assignment.completed) TextDecoration.LineThrough else TextDecoration.None,
            )
            if (assignment.note.isNotBlank()) {
                Text(assignment.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.forLanguageTag("vi-VN"))
                    .withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                    .format(assignment.dueAt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun courseDetailMessage(message: CourseMessage): String = when (message) {
    CourseMessage.INVALID_DETAILS -> stringResource(R.string.courses_invalid_details)
    CourseMessage.INVALID_JOIN_CODE -> stringResource(R.string.courses_invalid_join_code)
    CourseMessage.CLASS_NOT_FOUND -> stringResource(R.string.courses_not_found)
    CourseMessage.ALREADY_MEMBER -> stringResource(R.string.courses_already_member)
    CourseMessage.NETWORK_ERROR, CourseMessage.LOAD_ERROR -> stringResource(R.string.courses_network_error)
}

@Preview(showBackground = true)
@Composable
private fun CourseDetailScreenPortraitPreview() {
    DueSoonTheme {
        CourseDetailScreen(
            state = CourseDetailUiState(
                course = Course("c1", "Mobile App Development", "IT133IU", "MAD26A", true),
                assignments = listOf(Assignment("a1", "Lab 3 – Jetpack Compose", "Nộp trên Blackboard", Instant.now(), "c1", "IT133IU")),
                isLoading = false,
            ),
            onBack = {},
            onPostAssignment = {},
            onTabSelected = {},
            onMessageShown = {},
            onRefresh = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun CourseDetailScreenLandscapePreview() {
    DueSoonTheme(darkTheme = true) {
        CourseDetailScreen(
            state = CourseDetailUiState(
                course = Course("c1", "Mobile App Development", "IT133IU", "MAD26A", true),
                selectedTab = CourseDetailTab.MEMBERS,
                members = listOf(CourseMember("u2", "Khôi", "khoi@example.com", false, 1, 2)),
                isLoading = false,
            ),
            onBack = {},
            onPostAssignment = {},
            onTabSelected = {},
            onMessageShown = {},
            onRefresh = {},
        )
    }
}
