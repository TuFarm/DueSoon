package com.duesoon.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duesoon.ui.theme.DueSoonTheme

@Composable
fun LoginRoute(onLoggedIn: () -> Unit, onRegisterClick: () -> Unit) {
    val viewModel: AuthViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onLoggedIn()
    }
    LoginScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePassword = viewModel::onTogglePassword,
        onSubmit = authSubmit(viewModel, register = false),
        onRegisterClick = onRegisterClick,
        onMessageShown = viewModel::onMessageShown,
    )
}

@Composable
fun LoginScreen(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onRegisterClick: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthForm(
        state = state,
        onEmailChange = onEmailChange,
        onPasswordChange = onPasswordChange,
        onTogglePassword = onTogglePassword,
        onSubmit = onSubmit,
        onSwitchForm = onRegisterClick,
        onMessageShown = onMessageShown,
        modifier = modifier,
    )
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun LoginScreenPreview() {
    DueSoonTheme {
        LoginScreen(
            state = AuthUiState(), onEmailChange = {}, onPasswordChange = {},
            onTogglePassword = {}, onSubmit = {}, onRegisterClick = {}, onMessageShown = {},
        )
    }
}
