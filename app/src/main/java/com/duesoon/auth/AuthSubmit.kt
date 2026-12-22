package com.duesoon.auth

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.duesoon.BuildConfig

/** Máy ảo Android 17 chặn 10.0.2.2 nếu thiếu quyền mạng cục bộ. Chỉ xin khi gửi form hợp lệ. */
@Composable
internal fun authSubmit(viewModel: AuthViewModel, register: Boolean): () -> Unit {
    val submit = if (register) viewModel::onRegister else viewModel::onLogin
    if (!BuildConfig.DEBUG || BuildConfig.USE_FAKE_API || Build.VERSION.SDK_INT < 37) return submit

    val context = LocalContext.current
    val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) submit() else viewModel.onLocalNetworkDenied()
    }
    return {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (!granted && !viewModel.uiState.value.validate(register).hasErrors) {
            launcher.launch(permission)
        } else {
            submit()
        }
    }
}
