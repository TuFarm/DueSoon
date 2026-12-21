package com.duesoon.ui.components

import androidx.annotation.StringRes
import com.duesoon.R
import com.duesoon.data.remote.NetworkResult

/** Một thông báo dùng một lần, cho phép thử lại khi lỗi có thể khắc phục. */
data class UiMessage(@param:StringRes val textRes: Int, val retryable: Boolean = false)

/** Thông báo mặc định. Từng màn hình có thể diễn giải riêng mã 401, 409 theo nghiệp vụ. */
fun NetworkResult<*>.toUiMessage(): UiMessage? = when (this) {
    is NetworkResult.Success -> null
    NetworkResult.NoInternet -> UiMessage(R.string.network_unreachable, retryable = true)
    NetworkResult.Timeout -> UiMessage(R.string.network_timeout, retryable = true)
    is NetworkResult.Unknown -> UiMessage(R.string.network_unknown)
    is NetworkResult.HttpError -> when (code) {
        400, 422 -> UiMessage(R.string.network_invalid)
        401 -> UiMessage(R.string.session_expired)
        403 -> UiMessage(R.string.network_forbidden)
        404 -> UiMessage(R.string.network_not_found)
        409 -> UiMessage(R.string.network_conflict)
        408, 429, in 500..599 -> UiMessage(R.string.network_server, retryable = true)
        else -> UiMessage(R.string.network_unknown)
    }
}
