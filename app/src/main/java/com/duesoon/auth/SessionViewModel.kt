package com.duesoon.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.R
import com.duesoon.data.remote.ConnectivityObserver
import com.duesoon.ui.components.UiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/** Chưa chọn màn đầu tiên cho tới khi đọc xong DataStore. */
data class SessionUiState(
    val session: SessionEvent? = null,
    val isOnline: Boolean = true,
    val message: UiMessage? = null,
)

/** Phạm vi Activity để mọi màn hình nhận cùng trạng thái phiên và mạng. */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val manager: SessionManager,
    connectivity: ConnectivityObserver,
) : ViewModel() {
    private val message = MutableStateFlow<UiMessage?>(null)

    val uiState = combine(manager.events, connectivity.isOnline, message) { session, online, notice ->
        SessionUiState(session, online, notice)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionUiState())

    fun onLogout() {
        viewModelScope.launch {
            try {
                manager.logout()
            } catch (_: IOException) {
                message.value = UiMessage(R.string.session_logout_failed, retryable = true)
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }
}
