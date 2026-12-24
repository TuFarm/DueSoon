package com.duesoon.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.duesoon.assignments.AssignmentListRoute
import com.duesoon.assignments.ListViewModel
import com.duesoon.auth.LoginRoute
import com.duesoon.auth.RegisterRoute
import com.duesoon.auth.SessionEvent
import com.duesoon.auth.SessionViewModel
import com.duesoon.courses.CourseDetailRoute
import com.duesoon.courses.CoursesRoute
import com.duesoon.editor.EditorRoute
import com.duesoon.settings.SettingsRoute
import com.duesoon.ui.components.ErrorSnackbar
import com.duesoon.ui.components.OfflineBanner

/**
 * Đồ thị điều hướng của toàn app. Màn hình nhận lambda, không tự giữ NavController.
 */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    pendingAssignmentId: String? = null,
    onAssignmentLinkHandled: () -> Unit = {},
) {
    val viewModel: SessionViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val session = state.session
    if (session == null) {
        // Có màu nền riêng, nếu không màn chờ sẽ trắng cả khi đang bật chế độ tối.
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator() }
        return
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigation = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    // Áp dụng cả khi Android khôi phục một back stack cũ sau khi phiên đã thay đổi.
    LaunchedEffect(session) {
        when (session) {
            SessionEvent.SignedIn -> navController.enterApp()
            SessionEvent.SignedOut -> if (!navController.currentDestination.isAuthScreen()) {
                navController.navigate(Login) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
                TopLevelDestination.entries.forEach { navController.clearBackStack(it.route) }
            }
        }
    }

    DueSoonAppScaffold(
        currentDestination = currentDestination,
        showNavigation = showNavigation,
        onNavigate = { destination ->
            navController.navigate(destination.route) {
                popUpTo<AssignmentList> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    ) {
        Column {
            OfflineBanner(isOnline = state.isOnline)
            val insets = if (state.isOnline) Modifier else Modifier.consumeWindowInsets(WindowInsets.statusBars)
            Box(Modifier.weight(1f).then(insets)) {
                DueSoonNavGraph(
                    navController, session, viewModel::onLogout, darkTheme, onDarkThemeChange,
                    pendingAssignmentId, onAssignmentLinkHandled,
                )
                Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) {
                    ErrorSnackbar(state.message, viewModel::onMessageShown, viewModel::onLogout)
                }
            }
        }
    }
}

private fun NavDestination?.isAuthScreen() = this != null && (hasRoute<Login>() || hasRoute<Register>())

private const val LINKED_ASSIGNMENT_KEY = "linked_assignment_id"

private fun NavHostController.enterApp() {
    if (!currentDestination.isAuthScreen()) return
    navigate(AssignmentList) {
        popUpTo(graph.id) { inclusive = true }
    }
}

@Composable
private fun DueSoonNavGraph(
    navController: NavHostController,
    session: SessionEvent,
    onLogout: () -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    pendingAssignmentId: String?,
    onAssignmentLinkHandled: () -> Unit,
) {
    // Giữ nguyên graph khi token thay đổi để chỉ điều hướng một lần.
    val start: Any = remember(navController) {
        if (session == SessionEvent.SignedIn) AssignmentList else Login
    }
    NavHost(navController = navController, startDestination = start) {
        composable<Login> {
            LoginRoute(
                onLoggedIn = navController::enterApp,
                onRegisterClick = { navController.navigate(Register) },
            )
        }
        composable<Register> {
            RegisterRoute(
                onRegistered = navController::enterApp,
                onBack = { navController.popBackStack() },
            )
        }
        composable<AssignmentList> { entry ->
            val listViewModel: ListViewModel = hiltViewModel()
            val linkedId by entry.savedStateHandle
                .getStateFlow<String?>(LINKED_ASSIGNMENT_KEY, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(linkedId) {
                linkedId?.let { id ->
                    listViewModel.onSelectAssignment(id)
                    entry.savedStateHandle[LINKED_ASSIGNMENT_KEY] = null
                }
            }
            AssignmentListRoute(
                onAddClick = { navController.navigate(Editor()) },
                onEditClick = { id -> navController.navigate(Editor(assignmentId = id)) },
                viewModel = listViewModel,
            )
        }
        composable<Editor> {
            EditorRoute(onDone = { navController.popBackStack() })
        }
        composable<Courses> {
            CoursesRoute(onCourseClick = { id -> navController.navigate(CourseDetail(id)) })
        }
        composable<CourseDetail> { entry ->
            val courseId = entry.toRoute<CourseDetail>().courseId
            CourseDetailRoute(
                onBack = { navController.popBackStack() },
                onPostAssignment = { navController.navigate(Editor(courseId = courseId)) },
            )
        }
        composable<Settings> {
            SettingsRoute(onLoggedOut = onLogout, darkTheme = darkTheme, onDarkThemeChange = onDarkThemeChange)
        }
    }

    LaunchedEffect(session, pendingAssignmentId) {
        val id = pendingAssignmentId ?: return@LaunchedEffect
        if (session != SessionEvent.SignedIn) return@LaunchedEffect
        navController.navigate(AssignmentList) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
        navController.currentBackStackEntry?.savedStateHandle?.set(LINKED_ASSIGNMENT_KEY, id)
        onAssignmentLinkHandled()
    }
}
