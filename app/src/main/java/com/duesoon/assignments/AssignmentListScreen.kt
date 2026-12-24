package com.duesoon.assignments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.R
import com.duesoon.data.model.Course
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.ui.components.GlassSnackbarHost
import com.duesoon.ui.components.GlassSurface
import com.duesoon.ui.components.glassSource
import com.duesoon.ui.theme.DueSoonTheme
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import java.time.Instant

/**
 * Route của màn hình "Bài tập": nối [ListViewModel] với bố cục thích ứng [AssignmentListDetail].
 * Giữ nguyên chữ ký `onAddClick` và `onEditClick` cho `AppNavHost`, đồng thời hỗ trợ sẵn
 * [initialAssignmentId] để mở thẳng bài tập khi xử lý deep link.
 */
@Composable
fun AssignmentListRoute(
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    initialAssignmentId: String? = null,
    viewModel: ListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val now = rememberCurrentMinuteInstant()

    LaunchedEffect(initialAssignmentId) {
        if (initialAssignmentId != null) {
            viewModel.onSelectAssignment(initialAssignmentId)
        }
    }

    AssignmentListDetail(
        state = state,
        onSelectAssignment = viewModel::onSelectAssignment,
        onQueryChange = viewModel::onQueryChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onCourseFilterChange = viewModel::onCourseFilterChange,
        onSortOrderChange = viewModel::onSortOrderChange,
        onClearFilters = viewModel::onClearFilters,
        onToggleDone = viewModel::onToggleDone,
        onDeleteAssignment = viewModel::onDeleteAssignment,
        onRefresh = viewModel::onRefresh,
        onRetryLoad = viewModel::onRetryLoad,
        onRetryMessageAction = viewModel::onRetryMessageAction,
        onMessageShown = viewModel::onMessageShown,
        onAddClick = onAddClick,
        onEditClick = onEditClick,
        now = now,
    )
}

/**
 * Cập nhật mốc thời gian [Instant] mỗi đầu phút thay vì mỗi lần gõ phím, giúp các thẻ bài tập
 * không bị recompose thừa khi người dùng tìm kiếm nhưng vẫn tự đếm ngược đúng theo phút.
 */
@Composable
private fun rememberCurrentMinuteInstant(): Instant {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val currentMillis = System.currentTimeMillis()
            val delayUntilNextMinute = 60_000L - (currentMillis % 60_000L)
            delay(delayUntilNextMinute)
            now = Instant.now()
        }
    }
    return now
}

/**
 * Khung danh sách bài tập stateless: thanh tiêu đề thu gọn khi cuộn (`enterAlwaysScrollBehavior`),
 * ô tìm kiếm cố định giữ focus bàn phím, hàng chip lọc cuộn cùng `LazyColumn` để tối ưu chiều dọc
 * khi xoay ngang, danh sách thẻ có `key` + `contentType`, kéo để đồng bộ và đủ trạng thái UI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentListScreen(
    state: ListUiState,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCourseFilterChange: (String?) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onToggleDone: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryMessageAction: () -> Unit,
    onMessageShown: () -> Unit,
    onAddClick: () -> Unit,
    onAssignmentClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = remember { SnackbarHostState() },
    manageMessages: Boolean = true,
    now: Instant = Instant.now(),
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val messageText = state.message?.let { stringResource(it.textRes) }
    val retryLabel = stringResource(R.string.action_retry)

    if (manageMessages && snackbarHostState != null) {
        LaunchedEffect(state.message, messageText) {
            val msg = state.message ?: return@LaunchedEffect
            val resolvedText = messageText ?: return@LaunchedEffect
            val actionLabel = if (msg.retryable) retryLabel else null
            val result = snackbarHostState.showSnackbar(
                message = resolvedText,
                actionLabel = actionLabel,
                withDismissAction = msg.retryable,
            )
            onMessageShown()
            if (result == SnackbarResult.ActionPerformed) {
                onRetryMessageAction()
            }
        }
    }

    val glassState = rememberHazeState()
    val scrolled by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.contentOffset < 0f || scrollBehavior.state.heightOffset < 0f }
    }
    val refreshState = rememberPullToRefreshState()
    Scaffold(
        // ListDetailPaneScaffold gọi requestFocus() vào pane đang hiện (cả lúc mở app). Không có
        // focusTarget ở đây thì focus rơi xuống ô tìm kiếm và bàn phím tự bật lên. Màn hình nhận
        // focus thay cho ô tìm kiếm; chạm vào ô thì bàn phím vẫn hiện như bình thường.
        modifier = modifier
            .focusTarget()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            // Một lớp mờ liền mạch để chữ trên thẻ không lọt qua khe quanh ô tìm kiếm.
            GlassSurface(
                state = if (scrolled) glassState else null,
                shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                tint = MaterialTheme.colorScheme.surface,
            ) {
                Column {
                    AssignmentListTopBar(
                        isLoading = state.isLoading,
                        hasLoadError = state.loadErrorRes != null,
                        totalCount = state.totalCount,
                        remainingCount = state.remainingCount,
                        sortOrder = state.sortOrder,
                        onSortOrderChange = onSortOrderChange,
                        scrollBehavior = scrollBehavior,
                    )
                    SearchField(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    )
                }
            }
        },
        floatingActionButton = {
            val shape = FloatingActionButtonDefaults.shape
            GlassSurface(
                // Lót màu đặc để bóng đổ không lọt qua kính trên máy không làm mờ được (API < 31).
                modifier = Modifier.shadow(6.dp, shape)
                    .background(MaterialTheme.colorScheme.primaryContainer, shape),
                state = glassState,
                shape = shape,
                tint = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                FloatingActionButton(
                    onClick = onAddClick,
                    shape = shape,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.assignment_add),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                GlassSnackbarHost(snackbarHostState, glassState)
            }
        },
    ) { innerPadding ->
        // Cho thẻ cuộn sau kính nhưng giữ hàng lọc và chỉ báo làm mới dưới ô tìm kiếm.
        val direction = LocalLayoutDirection.current
        val headerHeight = innerPadding.calculateTopPadding()
        Box(
            modifier = Modifier
                .padding(
                    start = innerPadding.calculateStartPadding(direction),
                    end = innerPadding.calculateEndPadding(direction),
                    bottom = innerPadding.calculateBottomPadding(),
                )
                .consumeWindowInsets(innerPadding)
                .fillMaxSize()
                .imePadding()
                .glassSource(glassState),
        ) {
            when {
                state.isLoading -> Box(
                    modifier = Modifier.padding(top = headerHeight).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
                state.loadErrorRes != null -> AssignmentListErrorState(
                    message = stringResource(state.loadErrorRes),
                    onRetry = onRetryLoad,
                    modifier = Modifier.padding(top = headerHeight).fillMaxSize(),
                )
                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    state = refreshState,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = refreshState,
                            isRefreshing = state.isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = headerHeight),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = headerHeight + 2.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(
                            key = "filter_row",
                            contentType = "filter_row",
                        ) {
                            FilterRow(
                                statusFilter = state.statusFilter,
                                selectedCourseId = state.selectedCourseId,
                                courses = state.courses,
                                onStatusChange = onStatusFilterChange,
                                onCourseChange = onCourseFilterChange,
                            )
                        }

                        if (state.items.isEmpty()) {
                            item(
                                key = "empty_state",
                                contentType = "empty_state",
                            ) {
                                AssignmentListEmptyState(
                                    hasTotalItems = state.totalCount > 0 || state.hasActiveFilters,
                                    onAddClick = onAddClick,
                                    onClearFilters = onClearFilters,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 24.dp),
                                )
                            }
                        } else {
                            items(
                                items = state.items,
                                key = { it.id },
                                contentType = { "assignment_card" },
                            ) { assignment ->
                                AssignmentCard(
                                    assignment = assignment,
                                    onToggleDone = { done -> onToggleDone(assignment.id, done) },
                                    onClick = { onAssignmentClick(assignment.id) },
                                    selected = assignment.id == state.selectedAssignmentId,
                                    now = now,
                                    modifier = Modifier
                                        .animateItem()
                                        .padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignmentListTopBar(
    isLoading: Boolean,
    hasLoadError: Boolean,
    totalCount: Int,
    remainingCount: Int,
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
        ),
        navigationIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_duesoon_mark),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.padding(start = 16.dp),
            )
        },
        title = {
            Column {
                Text(text = stringResource(R.string.nav_assignments))
                if (!isLoading && !hasLoadError) {
                    val subtitle = if (totalCount > 0 && remainingCount == 0) {
                        stringResource(R.string.assignment_all_done)
                    } else {
                        stringResource(R.string.assignment_remaining_count, remainingCount)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        // onSurfaceVariant chỉ đạt 4,2:1 trên kính khi thẻ tối màu cuộn phía sau.
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        actions = {
            Box {
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = stringResource(R.string.assignment_sort_label),
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.assignment_sort_due_asc)) },
                        leadingIcon = if (sortOrder == SortOrder.DUE_ASC) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                        onClick = {
                            sortMenuExpanded = false
                            onSortOrderChange(SortOrder.DUE_ASC)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.assignment_sort_due_desc)) },
                        leadingIcon = if (sortOrder == SortOrder.DUE_DESC) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else {
                            null
                        },
                        onClick = {
                            sortMenuExpanded = false
                            onSortOrderChange(SortOrder.DUE_DESC)
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun AssignmentListEmptyState(
    hasTotalItems: Boolean,
    onAddClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(
                if (hasTotalItems) {
                    R.string.assignment_filter_empty_title
                } else {
                    R.string.assignment_empty_title
                },
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                if (hasTotalItems) {
                    R.string.assignment_filter_empty_subtitle
                } else {
                    R.string.assignment_empty_subtitle
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = if (hasTotalItems) onClearFilters else onAddClick,
        ) {
            Text(
                text = stringResource(
                    if (hasTotalItems) {
                        R.string.assignment_clear_filters
                    } else {
                        R.string.assignment_add
                    },
                ),
            )
        }
    }
}

@Composable
private fun AssignmentListErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onRetry) {
            Text(text = stringResource(R.string.action_retry))
        }
    }
}

private val PreviewScreenNow: Instant = Instant.parse("2026-12-21T03:00:00Z")

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun AssignmentListScreenPreview() {
    val samples = FakeAssignmentRepository.sampleAssignments(PreviewScreenNow)
    DueSoonTheme {
        AssignmentListScreen(
            state = ListUiState(
                isLoading = false,
                items = samples,
                courses = listOf(
                    Course("c1", "Mobile App Development", "IT133IU", "MAD26A", isOwner = true),
                    Course("c2", "Software Engineering", "IT076IU", "SE2026", isOwner = false),
                ),
                totalCount = samples.size,
                remainingCount = samples.count { !it.completed },
            ),
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onAssignmentClick = {},
            now = PreviewScreenNow,
        )
    }
}

@Preview(name = "Empty", showBackground = true)
@Composable
private fun AssignmentListScreenEmptyPreview() {
    DueSoonTheme {
        AssignmentListScreen(
            state = ListUiState(isLoading = false),
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onAssignmentClick = {},
            now = PreviewScreenNow,
        )
    }
}

@Preview(name = "Error", showBackground = true)
@Composable
private fun AssignmentListScreenErrorPreview() {
    DueSoonTheme {
        AssignmentListScreen(
            state = ListUiState(
                isLoading = false,
                loadErrorRes = R.string.assignment_err_load,
            ),
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onAssignmentClick = {},
            now = PreviewScreenNow,
        )
    }
}
