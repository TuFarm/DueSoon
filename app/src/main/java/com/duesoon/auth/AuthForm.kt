package com.duesoon.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.duesoon.BuildConfig
import com.duesoon.R
import com.duesoon.ui.components.ErrorSnackbar

/** Hai màn dùng chung form, chỉ đăng ký mới có ô tên hiển thị. */
@Composable
internal fun AuthForm(
    state: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    onSwitchForm: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    onNameChange: ((String) -> Unit)? = null,
) {
    val register = onNameChange != null
    val enabled = !state.isLoading && !state.isAuthenticated
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        onSubmit()
    }

    Scaffold(
        modifier = modifier.imePadding(),
        snackbarHost = { ErrorSnackbar(state.message, onMessageShown, submit) },
    ) { padding ->
        AuthLayout(register, enabled, onSwitchForm, Modifier.padding(padding)) {
            if (onNameChange != null) {
                AuthField(
                    value = state.displayName, onChange = onNameChange,
                    label = R.string.auth_name, icon = Icons.Outlined.Person,
                    enabled = enabled, error = state.nameError,
                    options = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
            }
            AuthField(
                value = state.email, onChange = onEmailChange,
                label = R.string.auth_email, icon = Icons.Outlined.Email,
                enabled = enabled, error = state.emailError,
                options = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            AuthField(
                value = state.password, onChange = onPasswordChange,
                label = R.string.auth_password, icon = Icons.Outlined.Lock,
                enabled = enabled, error = state.passwordError,
                hint = if (register) R.string.auth_password_hint else null,
                options = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                actions = KeyboardActions(onDone = { submit() }),
                transformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    IconButton(onClick = onTogglePassword, enabled = enabled) {
                        Icon(
                            if (state.passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(
                                if (state.passwordVisible) R.string.auth_hide_password else R.string.auth_show_password,
                            ),
                        )
                    }
                },
            )
            Button(
                onClick = submit,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(if (register) R.string.auth_create_account else R.string.auth_login))
                }
            }
        }
    }
}

@Composable
private fun AuthLayout(
    register: Boolean,
    enabled: Boolean,
    onSwitchForm: () -> Unit,
    modifier: Modifier,
    fields: @Composable () -> Unit,
) {
    val switchForm: @Composable () -> Unit = {
        TextButton(onClick = onSwitchForm, enabled = enabled) {
            val prompt = stringResource(if (register) R.string.auth_existing_user else R.string.auth_new_user)
            val action = stringResource(if (register) R.string.auth_login else R.string.auth_register)
            Text("$prompt $action")
        }
    }
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val wide = maxWidth >= 660.dp
        Row(
            modifier = Modifier.widthIn(max = if (wide) 920.dp else 480.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (wide) 10.dp else 20.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (wide) {
                Column(Modifier.weight(0.8f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuthHeader(register, Modifier.fillMaxWidth())
                    switchForm()
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!wide) AuthHeader(register, Modifier.fillMaxWidth().padding(bottom = 12.dp))
                fields()
                if (!wide) switchForm()
            }
        }
    }
}

@Composable
private fun AuthHeader(register: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = MaterialTheme.shapes.medium, color = colors.primary) {
                Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(44.dp).padding(9.dp))
            }
            Text(stringResource(R.string.app_name), style = type.titleLarge, fontWeight = FontWeight.Bold, color = colors.primary)
        }
        Spacer(Modifier.height(28.dp))
        Text(
            stringResource(if (register) R.string.auth_create_account else R.string.auth_login),
            style = type.headlineLarge, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(if (register) R.string.auth_register_hint else R.string.auth_login_hint),
            style = type.bodyLarge, color = colors.onSurfaceVariant,
        )
        if (BuildConfig.USE_FAKE_API) {
            Text(stringResource(R.string.auth_fake_hint), color = colors.tertiary, style = type.labelMedium)
        }
    }
}

@Composable
private fun AuthField(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    icon: ImageVector,
    enabled: Boolean,
    error: Int?,
    options: KeyboardOptions,
    hint: Int? = null,
    actions: KeyboardActions = KeyboardActions.Default,
    transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val supporting = error ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = trailing,
        isError = error != null,
        supportingText = if (supporting == null) null else { { Text(stringResource(supporting)) } },
        keyboardOptions = options,
        keyboardActions = actions,
        visualTransformation = transformation,
        shape = MaterialTheme.shapes.medium,
    )
}
