package com.duesoon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.duesoon.navigation.AppNavHost
import com.duesoon.ui.theme.DueSoonTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Activity DUY NHẤT của app. Chỉ gọi `setContent {}`; mọi màn hình là hàm @Composable
 * và được điều hướng bằng Navigation Compose trong [AppNavHost].
 *
 * Owner: Trí (khung), Bảo (theme + điều hướng).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DueSoonTheme {
                AppNavHost()
            }
        }
    }
}
