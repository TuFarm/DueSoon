package com.duesoon.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.R
import com.duesoon.data.remote.NetworkResult
import com.duesoon.ui.components.UiMessage
import com.duesoon.ui.components.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Kiểm tra dữ liệu trước khi gọi repository và không gửi lặp khi đang chờ. */
@HiltViewModel
class AuthViewModel @Inject constructor(private val repository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update {
        it.copy(email = value, emailError = null, message = null)
    }

    fun onPasswordChange(value: String) = _uiState.update {
        it.copy(password = value, passwordError = null, message = null)
    }

    fun onNameChange(value: String) = _uiState.update {
        it.copy(displayName = value, nameError = null, message = null)
    }

    fun onTogglePassword() = _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    fun onLocalNetworkDenied() = _uiState.update {
        it.copy(message = UiMessage(R.string.network_local_denied))
    }

    fun onLogin() = submit(register = false)

    fun onRegister() = submit(register = true)

    private fun submit(register: Boolean) {
        val state = uiState.value
        if (state.isLoading || state.isAuthenticated) return
        val form = state.validate(register)
        _uiState.value = form.copy(isLoading = !form.hasErrors)
        if (form.hasErrors) return

        viewModelScope.launch {
            val result = if (register) {
                repository.register(form.email.trim(), form.password, form.displayName.trim())
            } else {
                repository.login(form.email.trim(), form.password)
            }
            val message = when {
                result is NetworkResult.HttpError && result.code == 401 && !register ->
                    UiMessage(R.string.auth_invalid_credentials)
                result is NetworkResult.HttpError && result.code == 409 && register ->
                    UiMessage(R.string.auth_duplicate_email)
                else -> result.toUiMessage()
            }
            _uiState.update {
                if (result is NetworkResult.Success) AuthUiState(isAuthenticated = true)
                else it.copy(isLoading = false, message = message)
            }
        }
    }
}
