package com.duesoon.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldLayout
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.window.core.layout.WindowSizeClass
import com.duesoon.ui.components.GlassSurface

/**
 * Khung điều hướng chính. NavigationSuiteScaffoldLayout dành chỗ cho thanh nổi:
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

    var barHeight by remember { mutableIntStateOf(0) }

    // Cùng màu nền với các màn hình để không lộ đường nối quanh thanh nổi.
    Surface(color = MaterialTheme.colorScheme.background) {
        NavigationSuiteScaffoldLayout(
            layoutType = layoutType,
            navigationSuite = {
                if (showNavigation) {
                    GlassNavigation(
                        layoutType = layoutType,
                        currentDestination = currentDestination,
                        onNavigate = onNavigate,
                        modifier = Modifier.onSizeChanged { barHeight = it.height },
                    )
                }
            },
            content = {
                // Rail đã chừa phần khuyết màn hình, tránh trừ lần nữa ở pane danh sách.
                val insets = when (layoutType) {
                    NavigationSuiteType.NavigationRail -> railInsets.only(WindowInsetsSides.Start)
                    // Nội dung đã nằm trên cả thanh nổi. Không trừ thì imePadding cộng thừa chiều cao này.
                    NavigationSuiteType.NavigationBar -> WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                        .union(WindowInsets(bottom = barHeight))
                    else -> WindowInsets(0)
                }
                Box(Modifier.consumeWindowInsets(insets), propagateMinConstraints = true) { content() }
            },
        )
    }
}

/** Không dùng safeDrawing vì có cả bàn phím, rail sẽ bị bóp lại và mất tab khi đang gõ. */
private val railInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

@Composable
private fun GlassNavigation(
    layoutType: NavigationSuiteType,
    currentDestination: NavDestination?,
    onNavigate: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rail = layoutType == NavigationSuiteType.NavigationRail
    val insets = if (rail) {
        railInsets.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
    } else {
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
    }
    val labels = TopLevelDestination.entries.associateWith { stringResource(it.labelRes) }
    val colors = MaterialTheme.colorScheme
    val itemColors = NavigationSuiteDefaults.itemColors(
        navigationBarItemColors = NavigationBarItemDefaults.colors(
            indicatorColor = colors.primary,
            selectedIconColor = colors.onPrimary,
            selectedTextColor = colors.onSurface,
        ),
        navigationRailItemColors = NavigationRailItemDefaults.colors(
            indicatorColor = colors.primary,
            selectedIconColor = colors.onPrimary,
            selectedTextColor = colors.onSurface,
        ),
    )
    val shape = MaterialTheme.shapes.extraLarge
    // Thanh nằm ngoài vùng cuộn. Dùng nền chuyển màu thay vì ghi hình toàn bộ NavHost.
    val gradient = Brush.linearGradient(listOf(colors.primaryContainer, colors.surface, colors.tertiaryContainer))
    Box(
        modifier.windowInsetsPadding(insets)
            .padding(horizontal = if (rail) 8.dp else 16.dp, vertical = if (rail) 12.dp else 6.dp)
            .shadow(5.dp, shape)
            .background(gradient, shape),
    ) {
        GlassSurface(shape = shape) {
            NavigationSuite(
                layoutType = layoutType,
                colors = NavigationSuiteDefaults.colors(
                    navigationBarContainerColor = Color.Transparent,
                    navigationRailContainerColor = Color.Transparent,
                ),
            ) {
                TopLevelDestination.entries.forEach { destination ->
                    val label = labels.getValue(destination)
                    item(
                        selected = currentDestination.isOn(destination),
                        onClick = { onNavigate(destination) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(label) },
                        colors = itemColors,
                    )
                }
            }
        }
    }
}

/** `true` nếu [this] nằm trong nhánh của [destination]. */
fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
