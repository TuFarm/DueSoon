package com.duesoon.assignments

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldDestinationItem
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.data.model.Course
import com.duesoon.data.repo.FakeAssignmentRepository
import com.duesoon.ui.theme.DueSoonTheme
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Giao diện thích ứng danh sách – chi tiết bằng [ListDetailPaneScaffold]:
 * - Màn hình hẹp (Compact): chỉ hiện danh sách; bấm thẻ mở chi tiết; bấm Back quay lại danh sách.
 * - Màn hình trung bình / rộng (điện thoại ngang, tablet): hiện danh sách bên trái và chi tiết bên phải.
 * - Đồng bộ hai chiều với [ListUiState.selectedAssignmentId] (lưu trong `SavedStateHandle`) để giữ
 *   bài tập đang chọn qua cả xoay màn hình lẫn khi tiến trình được hệ thống khôi phục.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun AssignmentListDetail(
    state: ListUiState,
    onSelectAssignment: (String?) -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCourseFilterChange: (String?) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onToggleDone: (String, Boolean) -> Unit,
    onDeleteAssignment: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryMessageAction: () -> Unit,
    onMessageShown: () -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    now: Instant = Instant.now(),
) {
    val baseDirective = calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth(
        currentWindowAdaptiveInfoV2(),
    )
    val directive = if (baseDirective.maxHorizontalPartitions == 1) {
        baseDirective
    } else {
        baseDirective.copy(
            horizontalPartitionSpacerSize = 12.dp,
            defaultPanePreferredWidth = 320.dp,
        )
    }
    val navigator = rememberListDetailPaneScaffoldNavigator<String>(
        scaffoldDirective = directive,
        initialDestinationHistory = buildList {
            add(ThreePaneScaffoldDestinationItem(ListDetailPaneScaffoldRole.List))
            if (state.selectedAssignmentId != null) {
                add(
                    ThreePaneScaffoldDestinationItem(
                        ListDetailPaneScaffoldRole.Detail,
                        state.selectedAssignmentId,
                    ),
                )
            }
        },
    )
    val scope = rememberCoroutineScope()
    val isSinglePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1

    // Đồng bộ navigator khi selectedAssignmentId thay đổi từ ViewModel (xoá bài hoặc mở từ deep link).
    LaunchedEffect(state.selectedAssignmentId) {
        val targetId = state.selectedAssignmentId
        val currentKey = navigator.currentDestination?.contentKey
        if (targetId == null) {
            if (currentKey != null) {
                while (navigator.canNavigateBack(BackNavigationBehavior.PopLatest)) {
                    navigator.navigateBack(BackNavigationBehavior.PopLatest)
                }
            }
        } else if (currentKey != targetId) {
            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, targetId)
        }
    }

    val navigateBackToList: () -> Unit = {
        onSelectAssignment(null)
        scope.launch { navigator.navigateBack() }
    }

    BackHandler(enabled = navigator.canNavigateBack()) {
        navigateBackToList()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.let { stringResource(it.textRes) }
    val retryLabel = stringResource(R.string.action_retry)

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

    // Ở chế độ hai khung, thanh 3 nút và phần khuyết camera bên phải nằm cạnh khung chi tiết.
    val listInsets = if (isSinglePane) {
        Modifier
    } else {
        Modifier.consumeWindowInsets(
            WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.End),
        )
    }

    ListDetailPaneScaffold(
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        modifier = modifier,
        listPane = {
            AnimatedPane {
                AssignmentListScreen(
                    modifier = listInsets,
                    state = state,
                    onQueryChange = onQueryChange,
                    onStatusFilterChange = onStatusFilterChange,
                    onCourseFilterChange = onCourseFilterChange,
                    onSortOrderChange = onSortOrderChange,
                    onClearFilters = onClearFilters,
                    onToggleDone = onToggleDone,
                    onRefresh = onRefresh,
                    onRetryLoad = onRetryLoad,
                    onRetryMessageAction = onRetryMessageAction,
                    onMessageShown = onMessageShown,
                    onAddClick = onAddClick,
                    onAssignmentClick = { id ->
                        onSelectAssignment(id)
                        scope.launch {
                            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, id)
                        }
                    },
                    snackbarHostState = if (isSinglePane) snackbarHostState else null,
                    manageMessages = false,
                    now = now,
                )
            }
        },
        detailPane = {
            AnimatedPane {
                AssignmentDetailPane(
                    assignment = state.selectedAssignment,
                    canModify = state.canModifySelected,
                    showBackButton = isSinglePane && state.selectedAssignment != null,
                    onBack = navigateBackToList,
                    onToggleDone = onToggleDone,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteAssignment,
                    snackbarHostState = snackbarHostState,
                    now = now,
                )
            }
        },
    )
}

private val PreviewAdaptiveNow: Instant = Instant.parse("2026-12-21T03:00:00Z")

private fun previewAdaptiveState(selectedId: String? = null): ListUiState {
    val samples = FakeAssignmentRepository.sampleAssignments(PreviewAdaptiveNow)
    val courses = listOf(
        Course("c1", "Mobile App Development", "IT133IU", "MAD26A", isOwner = true),
        Course("c2", "Software Engineering", "IT076IU", "SE2026", isOwner = false),
    )
    val selected = selectedId?.let { id -> samples.firstOrNull { it.id == id } }
    return ListUiState(
        isLoading = false,
        items = samples,
        courses = courses,
        totalCount = samples.size,
        remainingCount = samples.count { !it.completed },
        selectedAssignmentId = selected?.id,
        selectedAssignment = selected,
        canModifySelected = selected?.let { ListViewModel.canModify(it, courses) } ?: false,
    )
}

@Preview(name = "Portrait – List Only", showBackground = true)
@Composable
private fun AssignmentListDetailPortraitPreview() {
    DueSoonTheme {
        AssignmentListDetail(
            state = previewAdaptiveState(),
            onSelectAssignment = {},
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onDeleteAssignment = {},
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onEditClick = {},
            now = PreviewAdaptiveNow,
        )
    }
}

@Preview(name = "Landscape – Empty Detail", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun AssignmentListDetailLandscapeEmptyPreview() {
    DueSoonTheme {
        AssignmentListDetail(
            state = previewAdaptiveState(),
            onSelectAssignment = {},
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onDeleteAssignment = {},
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onEditClick = {},
            now = PreviewAdaptiveNow,
        )
    }
}

@Preview(name = "Landscape – Selected Detail", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun AssignmentListDetailLandscapeSelectedPreview() {
    DueSoonTheme {
        AssignmentListDetail(
            state = previewAdaptiveState(selectedId = "a1"),
            onSelectAssignment = {},
            onQueryChange = {},
            onStatusFilterChange = {},
            onCourseFilterChange = {},
            onSortOrderChange = {},
            onClearFilters = {},
            onToggleDone = { _, _ -> },
            onDeleteAssignment = {},
            onRefresh = {},
            onRetryLoad = {},
            onRetryMessageAction = {},
            onMessageShown = {},
            onAddClick = {},
            onEditClick = {},
            now = PreviewAdaptiveNow,
        )
    }
}
