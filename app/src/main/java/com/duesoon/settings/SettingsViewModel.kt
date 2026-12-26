package com.duesoon.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duesoon.reminder.ReminderNotificationControls
import com.duesoon.reminder.ReminderWorkScheduler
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
    private val scheduler: ReminderWorkScheduler,
    private val notifications: ReminderNotificationControls,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    private var retryOperation: (suspend () -> Unit)? = null

    init { load() }

    fun load() {
        if (_uiState.value.isSaving || _uiState.value.loggedOut) return
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            try {
                notifications.createChannels()
                val saved = repository.settings.first()
                _uiState.update { it.copy(settings = saved, isLoading = false) }
                // Lỗi WorkManager không được làm mất toàn bộ màn hình Cài đặt.
                if (saved.remindersEnabled && !notifications.canNotifyReminders()) {
                    onPermissionDenied()
                } else {
                    updateSettings {
                        val current = repository.settings.first()
                        scheduler.ensureScheduled(current)
                        if (!current.remindersEnabled) notifications.clearReminderNotifications()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, loadError = "Không thể tải cài đặt") }
            }
        }
    }

    fun onRemindersEnabled(enabled: Boolean) = updateSettings {
        if (enabled && !notifications.canNotifyReminders()) {
            disableReminders()
            _uiState.update { it.copy(message = "Chưa cấp quyền thông báo", openSystemSettingsAction = true) }
        } else if (enabled) {
            repository.setEnabled(true)
            scheduler.reschedule(repository.settings.first())
        } else {
            disableReminders()
        }
    }

    fun onPermissionDenied() = updateSettings {
        disableReminders()
        _uiState.update { it.copy(message = "Bạn cần cấp quyền để bật nhắc nhở",
            openSystemSettingsAction = true) }
    }

    fun onTimeChange(hour: Int, minute: Int) = updateSettings {
        repository.setTime(hour, minute)
        scheduler.reschedule(repository.settings.first())
    }

    /** Đồng bộ công tắc khi người dùng thu hồi quyền bên ngoài ứng dụng. */
    fun onResume() {
        if (_uiState.value.settings.remindersEnabled && !notifications.canNotifyReminders()) {
            onPermissionDenied()
        }
    }

    fun onTestReminder() {
        if (!notifications.canNotifyReminders()) {
            onPermissionDenied()
            return
        }
        if (!_uiState.value.settings.remindersEnabled) return
        updateSettings {
            if (repository.settings.first().remindersEnabled && notifications.canNotifyReminders()) {
                scheduler.runNow()
                _uiState.update { it.copy(message = "Đã yêu cầu kiểm tra bài sắp đến hạn") }
            }
        }
    }

    /** Việc xóa token thuộc auth; AppNavHost nhận onLoggedOut để kết nối SessionManager của Toàn. */
    fun onLogout() = updateSettings {
        // Đăng xuất vẫn cần thực hiện nếu WorkManager/DataStore nhắc nhở bị lỗi.
        // Sau khi auth xóa token, cài đặt nhắc theo phiên sẽ không còn hiệu lực.
        var cleanupFailed = false
        try {
            disableReminders()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cleanupFailed = true
        }
        try {
            notifications.clearNotifications()
        } catch (_: Exception) {
            cleanupFailed = true
        }
        _uiState.update {
            it.copy(loggedOut = true,
                message = if (cleanupFailed) "Không thể dọn toàn bộ lịch nhắc cũ" else null)
        }
    }

    /** Tiêu thụ sự kiện; nếu auth không xóa được token, người dùng có thể đăng xuất lại. */
    fun onLogoutHandled() = _uiState.update { it.copy(loggedOut = false) }

    /** Tắt cài đặt trước khi hủy work để worker đang chạy cũng không gửi thêm. */
    private suspend fun disableReminders() {
        repository.setEnabled(false)
        try {
            scheduler.cancel()
        } finally {
            notifications.clearReminderNotifications()
        }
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
