package com.duesoon.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.duesoon.assignments.AssignmentListRoute
import com.duesoon.auth.LoginRoute
import com.duesoon.auth.RegisterRoute
import com.duesoon.courses.CourseDetailRoute
import com.duesoon.courses.CoursesRoute
import com.duesoon.editor.EditorRoute
import com.duesoon.settings.SettingsRoute

/**
 * Đồ thị điều hướng của toàn app. Mỗi `composable<Route>` gọi một `XxxRoute`.
 * Màn hình KHÔNG tự giữ NavController: chúng nhận lambda (onBack, onXxxClick) từ đây.
 *
 * TODO(Bảo + Toàn – tuần 3):
 * - startDestination = AssignmentList nếu đã có token (đọc từ TokenStore), ngược lại Login.
 * - LaunchedEffect thu SessionManager.events: gặp 401 -> navigate(Login) và xoá back stack.
 *
 * Owner: Bảo.
 */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showNavigation = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    DueSoonAppScaffold(
        currentDestination = currentDestination,
        showNavigation = showNavigation,
        onNavigate = { destination ->
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    ) {
        NavHost(navController = navController, startDestination = Login) {
            composable<Login> {
                LoginRoute(
                    onLoggedIn = {
                        navController.navigate(AssignmentList) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    onRegisterClick = { navController.navigate(Register) },
                )
            }
            composable<Register> {
                RegisterRoute(
                    onRegistered = {
                        navController.navigate(AssignmentList) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<AssignmentList> {
                AssignmentListRoute(
                    onAddClick = { navController.navigate(Editor()) },
                    onEditClick = { id -> navController.navigate(Editor(assignmentId = id)) },
                )
            }
            composable<Editor>(
                deepLinks = listOf(
                    navDeepLink<Editor>(basePath = "duesoon://assignment/{assignmentId}"),
                ),
            ) {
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
                SettingsRoute(
                    onLoggedOut = {
                        navController.navigate(Login) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    darkTheme = darkTheme,
                    onDarkThemeChange = onDarkThemeChange,
                )
            }
        }
    }
}
