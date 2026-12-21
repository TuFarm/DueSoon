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
fun RegisterRoute(onRegistered: () -> Unit, onBack: () -> Unit) {
    val viewModel: AuthViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isAuthenticated) {
        if (state.isAuthenticated) onRegistered()
    }
    RegisterScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePassword = viewModel::onTogglePassword,
        onSubmit = authSubmit(viewModel, register = true),
        onBack = onBack,
        onMessageShown = viewModel::onMessageShown,
    )
}

@Composable
fun RegisterScreen(
    state: AuthUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthForm(
        state = state,
        onNameChange = onNameChange,
        onEmailChange = onEmailChange,
        onPasswordChange = onPasswordChange,
        onTogglePassword = onTogglePassword,
        onSubmit = onSubmit,
        onSwitchForm = onBack,
        onMessageShown = onMessageShown,
        modifier = modifier,
    )
}

@Preview(name = "Portrait", showBackground = true)
@Preview(name = "Landscape", showBackground = true, widthDp = 800, heightDp = 400)
@Composable
private fun RegisterScreenPreview() {
    DueSoonTheme {
        RegisterScreen(
            state = AuthUiState(), onNameChange = {}, onEmailChange = {}, onPasswordChange = {},
            onTogglePassword = {}, onSubmit = {}, onBack = {}, onMessageShown = {},
        )
    }
}
