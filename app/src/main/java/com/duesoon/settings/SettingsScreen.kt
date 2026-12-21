package com.duesoon.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duesoon.R
import com.duesoon.ui.components.DueSoonTopBar
import com.duesoon.ui.theme.DueSoonTheme

/** Route wrapper for display preferences and the existing logout action. */
@Composable
fun SettingsRoute(
    onLoggedOut: () -> Unit,
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
) {
    SettingsScreen(
        onLoggedOut = onLoggedOut,
        darkTheme = darkTheme,
        onDarkThemeChange = onDarkThemeChange,
    )
}

/** Settings screen with a persistent app appearance control. */
@Composable
fun SettingsScreen(
    onLoggedOut: () -> Unit,
    darkTheme: Boolean = false,
    onDarkThemeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { DueSoonTopBar(title = stringResource(R.string.nav_settings)) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_appearance_title),
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_dark_mode_title)) },
                supportingContent = { Text(stringResource(R.string.settings_dark_mode_summary)) },
                trailingContent = {
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = onDarkThemeChange,
                    )
                },
            )
            HorizontalDivider()
            TextButton(onClick = onLoggedOut) {
                Text(stringResource(R.string.settings_logout))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenLightPreview() {
    DueSoonTheme(darkTheme = false) {
        SettingsScreen(onLoggedOut = {})
    }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun SettingsScreenDarkPreview() {
    DueSoonTheme(darkTheme = true) {
        SettingsScreen(onLoggedOut = {}, darkTheme = true)
    }
}
