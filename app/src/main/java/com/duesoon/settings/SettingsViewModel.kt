package com.duesoon.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.reminder.NotificationHelper
import com.duesoon.reminder.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Trạng thái duy nhất cho màn hình Cài đặt. */
data class SettingsUiState(
    val settings: ReminderSettings = ReminderSettings(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val message: String? = null,
    val openSystemSettingsAction: Boolean = false,
    val retryAvailable: Boolean = false,
    val loggedOut: Boolean = false,
)

/** Ghi DataStore trước, sau đó cập nhật lịch WorkManager. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val notifications: NotificationHelper,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    private var retryOperation: (suspend () -> Unit)? = null

    init { load() }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                notifications.createChannels()
                val saved = repository.settings.first()
                if (saved.remindersEnabled && !notifications.canNotify()) {
                    repository.setEnabled(false)
                    scheduler.cancel()
                    _uiState.update {
                        it.copy(settings = saved.copy(remindersEnabled = false), isLoading = false,
                            message = "Quyền thông báo đã bị tắt", openSystemSettingsAction = true)
                    }
                } else {
                    _uiState.update { it.copy(settings = saved, isLoading = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = "Không thể tải cài đặt") }
            }
        }
    }

    fun onRemindersEnabled(enabled: Boolean) = updateSettings {
        if (enabled && !notifications.canNotify()) {
            repository.setEnabled(false)
            scheduler.cancel()
            _uiState.update { it.copy(message = "Chưa cấp quyền thông báo", openSystemSettingsAction = true) }
        } else {
            repository.setEnabled(enabled)
            scheduler.reschedule(repository.settings.first())
        }
    }

    fun onPermissionDenied() = updateSettings {
        repository.setEnabled(false)
        scheduler.cancel()
        _uiState.update { it.copy(message = "Bạn cần cấp quyền để bật nhắc nhở",
            openSystemSettingsAction = true) }
    }

    fun onTimeChange(hour: Int, minute: Int) = updateSettings {
        repository.setTime(hour, minute)
        scheduler.reschedule(repository.settings.first())
    }

    /** Đồng bộ công tắc khi người dùng thu hồi quyền bên ngoài ứng dụng. */
    fun onResume() {
        if (_uiState.value.settings.remindersEnabled && !notifications.canNotify()) {
            onPermissionDenied()
        }
    }

    fun onTestReminder() {
        if (!notifications.canNotify()) {
            onPermissionDenied()
            return
        }
        if (!_uiState.value.settings.remindersEnabled) return
        try {
            scheduler.runNow()
            _uiState.update { it.copy(message = "Đã yêu cầu kiểm tra bài sắp đến hạn") }
        } catch (e: Exception) {
            _uiState.update { it.copy(message = "Không thể yêu cầu kiểm tra thông báo") }
        }
    }

    /** Việc xóa token thuộc auth; AppNavHost nhận onLoggedOut để kết nối SessionManager của Toàn. */
    fun onLogout() = updateSettings {
        repository.setEnabled(false)
        scheduler.cancel()
        notifications.clearNotifications()
        _uiState.update { it.copy(loggedOut = true) }
    }

    fun onMessageShown() = _uiState.update {
        it.copy(message = null, openSystemSettingsAction = false, retryAvailable = false)
    }

    fun onRetryUpdate() {
        retryOperation?.let { updateSettings(it) }
    }

    private fun updateSettings(operation: suspend () -> Unit) {
        if (_uiState.value.isLoading || _uiState.value.isSaving || _uiState.value.loggedOut) return
        retryOperation = operation
        _uiState.update { it.copy(isSaving = true, message = null, openSystemSettingsAction = false, retryAvailable = false) }
        viewModelScope.launch {
            try {
                operation()
                retryOperation = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Không thể cập nhật cài đặt. Vui lòng thử lại.", retryAvailable = true, openSystemSettingsAction = false) }
            } finally {
                try {
                    val saved = repository.settings.first()
                    _uiState.update { it.copy(settings = saved, isSaving = false) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update { it.copy(isSaving = false, loadError = "Không thể đọc cài đặt") }
                }
            }
        }
    }
}
