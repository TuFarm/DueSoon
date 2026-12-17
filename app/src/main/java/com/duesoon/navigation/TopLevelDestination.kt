package com.duesoon.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.duesoon.R

/** Ba đích đến cấp cao nhất hiển thị trên bottom bar / navigation rail. Owner: Bảo. */
enum class TopLevelDestination(
    val route: Any,
    val icon: ImageVector,
    @param:StringRes val labelRes: Int,
) {
    ASSIGNMENTS(AssignmentList, Icons.AutoMirrored.Filled.Assignment, R.string.nav_assignments),
    CLASSES(Courses, Icons.Filled.Groups, R.string.nav_classes),
    SETTINGS(Settings, Icons.Filled.Settings, R.string.nav_settings),
}
