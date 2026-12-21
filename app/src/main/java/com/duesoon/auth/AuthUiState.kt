package com.duesoon.auth

import androidx.annotation.StringRes
import com.duesoon.R
import com.duesoon.ui.components.UiMessage

/** Mỗi route có một bản riêng của form. Chỉ giữ mật khẩu trong bộ nhớ của ViewModel. */
data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val passwordVisible: Boolean = false,
    @param:StringRes val emailError: Int? = null,
    @param:StringRes val passwordError: Int? = null,
    @param:StringRes val nameError: Int? = null,
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val message: UiMessage? = null,
) {
    val hasErrors get() = emailError != null || passwordError != null || nameError != null
}

private val emailPattern = Regex(
    """[\w%+\-]+(?:\.[\w%+\-]+)*@(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?\.)+[a-zA-Z]{2,}""",
)

internal fun AuthUiState.validate(register: Boolean): AuthUiState {
    val name = displayName.trim()
    return copy(
        emailError = if (emailPattern.matches(email.trim())) null else R.string.auth_invalid_email,
        passwordError = if (password.codePointCount(0, password.length) < 6) R.string.auth_invalid_password else null,
        nameError = if (register && name.codePointCount(0, name.length) !in 1..100) R.string.auth_invalid_name else null,
        message = null,
    )
}
