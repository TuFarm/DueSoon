package com.duesoon.courses

import android.content.Intent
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.R
import com.duesoon.data.model.Course
import com.duesoon.ui.components.DueSoonTopBar
import com.duesoon.ui.components.EmptyState
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.components.LoadingBox
import com.duesoon.ui.components.glassSource
import com.duesoon.ui.theme.DueSoonTheme
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

/** Collects class state and forwards user actions to [CourseViewModel]. */
@Composable
fun CoursesRoute(
    onCourseClick: (String) -> Unit,
    viewModel: CourseViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CoursesScreen(
        state = state,
        onCourseClick = onCourseClick,
        onCreateClick = viewModel::onCreateDialog,
        onJoinClick = viewModel::onJoinDialog,
        onDismissDialog = viewModel::onDismissDialog,
        onNameChange = viewModel::onNameChange,
        onCodeChange = viewModel::onCodeChange,
        onJoinCodeChange = viewModel::onJoinCodeChange,
        onCreate = viewModel::onCreate,
        onJoin = viewModel::onJoin,
        onMessageShown = viewModel::onMessageShown,
        onRefresh = viewModel::onRefresh,
    )
}

/** Shared-class list with owner badges and create/join actions. */
@Composable
fun CoursesScreen(
    state: CoursesUiState,
    onCourseClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    onJoinClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onNameChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onJoinCodeChange: (String) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onMessageShown: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val glassState = rememberHazeState()
    val copiedMessage = stringResource(R.string.courses_copied)
    val messageText = state.message?.let { courseMessageText(it) }
    var menuExpanded by remember { mutableStateOf(false) }

    // Khi dialog mở, lỗi hiện ngay trong dialog. Snackbar nằm khuất phía sau và sẽ xoá mất lỗi đó.
    LaunchedEffect(messageText, state.dialog) {
        if (messageText != null && state.dialog == CourseDialogState.NONE) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            DueSoonTopBar(
                title = "DueSoon",
                showBrandMark = true,
                actions = {
                    androidx.compose.material3.IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.assignment_action_refresh))
                    }
                },
            )
        },
        snackbarHost = { GlassSnackbarHost(snackbarHostState, glassState) },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.courses_create_action)) },
                        onClick = {
                            menuExpanded = false
                            onCreateClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.courses_join_action)) },
                        onClick = {
                            menuExpanded = false
                            onJoinClick()
                        },
                    )
                }
                ExtendedFloatingActionButton(
                    onClick = { menuExpanded = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.courses_create_action)) },
                    shape = CircleShape,
                )
            }
        },
    ) { innerPadding ->
        // Chỉ ghi nền khi có lớp kính nổi. Không đưa chính Snackbar vào nguồn làm mờ.
        val showGlass = state.dialog != CourseDialogState.NONE || snackbarHostState.currentSnackbarData != null
        val body = Modifier.padding(innerPadding).then(if (showGlass) Modifier.glassSource(glassState) else Modifier)
        if (state.isLoading) {
            LoadingBox(modifier = body)
        } else if (state.courses.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.courses_empty_title),
                message = stringResource(R.string.courses_empty_message),
                modifier = body,
            )
        } else {
            LazyColumn(
                modifier = body,
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "courses_heading") {
                    Text(
                        text = stringResource(R.string.courses_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                items(state.courses, key = { it.id }) { course ->
                    CourseCard(course = course, onClick = { onCourseClick(course.id) })
                }
            }
        }
    }

    when (state.dialog) {
        CourseDialogState.CREATE, CourseDialogState.CREATED -> {
            CreateCourseDialog(
                glassState = glassState,
                name = state.name,
                courseCode = state.code,
                joinCode = state.createdCourse?.joinCode.takeIf { state.dialog == CourseDialogState.CREATED },
                isLoading = state.isSubmitting,
                errorMessage = state.message?.let { courseMessageText(it) },
                onNameChange = onNameChange,
                onCourseCodeChange = onCodeChange,
                onCreate = onCreate,
                onShare = { joinCode ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.courses_share_text, joinCode))
                    }
                    context.startActivity(Intent.createChooser(shareIntent, null))
                },
                onCopied = {
                    scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                },
                onDismiss = onDismissDialog,
            )
        }
        CourseDialogState.JOIN -> {
            JoinCourseDialog(
                glassState = glassState,
                joinCode = state.joinCode,
                isLoading = state.isSubmitting,
                errorMessage = state.message?.let { courseMessageText(it) },
                onJoinCodeChange = onJoinCodeChange,
                onJoin = onJoin,
                onDismiss = onDismissDialog,
            )
        }
        CourseDialogState.NONE -> Unit
    }
}

@Composable
private fun CourseCard(course: Course, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(course.name, style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                    Text(
                        text = course.code,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (course.isOwner) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                        Text(
                            text = stringResource(R.string.courses_owner_badge),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun courseMessageText(message: CourseMessage): String = when (message) {
    CourseMessage.INVALID_DETAILS -> stringResource(R.string.courses_invalid_details)
    CourseMessage.INVALID_JOIN_CODE -> stringResource(R.string.courses_invalid_join_code)
    CourseMessage.CLASS_NOT_FOUND -> stringResource(R.string.courses_not_found)
    CourseMessage.ALREADY_MEMBER -> stringResource(R.string.courses_already_member)
    CourseMessage.NETWORK_ERROR -> stringResource(R.string.courses_network_error)
    CourseMessage.LOAD_ERROR -> stringResource(R.string.courses_network_error)
}

@Preview(showBackground = true)
@Composable
private fun CoursesScreenPreview() {
    DueSoonTheme {
        CoursesScreen(
            state = CoursesUiState(
                isLoading = false,
                courses = listOf(
                    Course("c1", "Mobile App Development", "IT133IU", "MAD26A", true),
                    Course("c2", "Software Engineering", "IT076IU", "SE2026", false),
                ),
            ),
            onCourseClick = {},
            onCreateClick = {},
            onJoinClick = {},
            onDismissDialog = {},
            onNameChange = {},
            onCodeChange = {},
            onJoinCodeChange = {},
            onCreate = {},
            onJoin = {},
            onMessageShown = {},
            onRefresh = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun CoursesScreenLandscapePreview() {
    DueSoonTheme(darkTheme = true) {
        CoursesScreen(
            state = CoursesUiState(
                isLoading = false,
                courses = listOf(Course("c1", "Mobile App Development", "IT133IU", "MAD26A", true)),
            ),
            onCourseClick = {},
            onCreateClick = {},
            onJoinClick = {},
            onDismissDialog = {},
            onNameChange = {},
            onCodeChange = {},
            onJoinCodeChange = {},
            onCreate = {},
            onJoin = {},
            onMessageShown = {},
            onRefresh = {},
        )
    }
}
