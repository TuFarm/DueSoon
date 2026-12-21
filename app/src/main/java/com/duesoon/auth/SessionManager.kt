package com.duesoon.auth

import com.duesoon.data.remote.TokenStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import javax.inject.Inject
import javax.inject.Singleton

/** Trạng thái phiên, không chuyển giá trị token cho giao diện. */
enum class SessionEvent { SignedIn, SignedOut }

/** Phát lại trạng thái cuối kể cả khi nhận 401 lúc ứng dụng đang chạy nền. */
@Singleton
class SessionManager @Inject constructor(private val tokens: TokenStore) {
    val events: SharedFlow<SessionEvent> = tokens.token
        .map { if (it == null) SessionEvent.SignedOut else SessionEvent.SignedIn }
        .distinctUntilChanged()
        .shareIn(CoroutineScope(SupervisorJob() + Dispatchers.IO), SharingStarted.Lazily, replay = 1)

    suspend fun logout() = tokens.clear()

    suspend fun onUnauthorized(sentToken: String) = tokens.clear(expectedToken = sentToken)
}
