package com.duesoon

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.navigation.AppNavHost
import com.duesoon.navigation.assignmentIdFromDeepLink
import com.duesoon.ui.theme.DueSoonTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.dueSoonPreferences by preferencesDataStore(name = "duesoon_preferences")
private val DarkModeKey = booleanPreferencesKey("dark_mode")

/**
 * Activity DUY NHẤT của app. Chỉ gọi `setContent {}`; mọi màn hình là hàm @Composable
 * và được điều hướng bằng Navigation Compose trong [AppNavHost].
 *
 * Owner: Trí (khung), Bảo (theme + điều hướng).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var pendingAssignmentId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingAssignmentId = assignmentIdFromIntent(intent)
            ?: savedInstanceState?.getString(PENDING_ASSIGNMENT_KEY)
        enableEdgeToEdge()
        setContent {
            DueSoonRoot(this, pendingAssignmentId) {
                pendingAssignmentId = null
                if (intent.action == Intent.ACTION_VIEW) {
                    setIntent(Intent(this, MainActivity::class.java))
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        assignmentIdFromIntent(intent)?.let { pendingAssignmentId = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PENDING_ASSIGNMENT_KEY, pendingAssignmentId)
    }

    private fun assignmentIdFromIntent(intent: Intent?): String? =
        if (intent?.action == Intent.ACTION_VIEW) assignmentIdFromDeepLink(intent.dataString) else null

    private companion object {
        const val PENDING_ASSIGNMENT_KEY = "pending_assignment_id"
    }
}

@Composable
private fun DueSoonRoot(
    activity: ComponentActivity,
    pendingAssignmentId: String?,
    onAssignmentLinkHandled: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkMode by context.dueSoonPreferences.data
        .map { preferences -> preferences[DarkModeKey] ?: false }
        .collectAsStateWithLifecycle(initialValue = false)

    // Theo công tắc trong app, không theo hệ thống. Nếu không, API 26–28 hiện nút trắng trên nền sáng.
    LaunchedEffect(darkMode) {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkMode }
        activity.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }

    DueSoonTheme(darkTheme = darkMode) {
        AppNavHost(
            darkTheme = darkMode,
            pendingAssignmentId = pendingAssignmentId,
            onAssignmentLinkHandled = onAssignmentLinkHandled,
            onDarkThemeChange = { enabled ->
                scope.launch {
                    context.dueSoonPreferences.edit { preferences -> preferences[DarkModeKey] = enabled }
                }
            },
        )
    }
}
