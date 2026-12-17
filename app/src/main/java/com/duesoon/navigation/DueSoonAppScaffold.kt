package com.duesoon.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.window.core.layout.WindowSizeClass

/**
 * Khung điều hướng chính. NavigationSuiteScaffold tự chọn:
 * - Điện thoại dọc: bottom navigation bar.
 * - Điện thoại ngang / tablet: navigation rail bên trái.
 *
 * @param currentDestination đích hiện tại (để tô sáng tab đang chọn).
 * @param showNavigation ẩn thanh điều hướng ở các màn Login/Register/Editor...
 *
 * Owner: Bảo.
 */
@Composable
fun DueSoonAppScaffold(
    currentDestination: NavDestination?,
    showNavigation: Boolean,
    onNavigate: (TopLevelDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    // Chọn theo CHIỀU RỘNG: điện thoại xoay ngang (>= 600dp) cũng dùng rail.
    // (calculateFromAdaptiveInfo mặc định vẫn dùng bottom bar khi chiều cao thấp.)
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val layoutType = when {
        !showNavigation -> NavigationSuiteType.None
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) ->
            NavigationSuiteType.NavigationRail
        else -> NavigationSuiteType.NavigationBar
    }

    // navigationSuiteItems không phải hàm @Composable nên phải lấy chuỗi ở ngoài.
    val labels = TopLevelDestination.entries.associateWith { stringResource(it.labelRes) }

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val label = labels.getValue(destination)
                item(
                    selected = currentDestination.isOn(destination),
                    onClick = { onNavigate(destination) },
                    icon = { Icon(destination.icon, contentDescription = label) },
                    label = { Text(label) },
                )
            }
        },
    ) {
        content()
    }
}

/** `true` nếu [this] nằm trong nhánh của [destination]. */
fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
