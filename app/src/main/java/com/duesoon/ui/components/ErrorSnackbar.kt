package com.duesoon.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import com.duesoon.R

/** Đặt trong snackbarHost của Scaffold. Xoá thông báo cũ trước khi thử lại. */
@Composable
fun ErrorSnackbar(message: UiMessage?, onMessageShown: () -> Unit, onRetry: () -> Unit) {
    val host = remember { SnackbarHostState() }
    val retry = rememberUpdatedState(onRetry)
    val shown = rememberUpdatedState(onMessageShown)
    val text = message?.let { stringResource(it.textRes) }
    val action = if (message?.retryable == true) stringResource(R.string.action_retry) else null

    LaunchedEffect(message) {
        if (text == null) return@LaunchedEffect
        val result = host.showSnackbar(text, actionLabel = action, duration = SnackbarDuration.Long)
        shown.value()
        if (result == SnackbarResult.ActionPerformed) retry.value()
    }
    SnackbarHost(host)
}
