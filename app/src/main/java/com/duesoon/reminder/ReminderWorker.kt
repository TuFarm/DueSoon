package com.duesoon.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.duesoon.data.repo.AssignmentRepository
import com.duesoon.data.remote.TokenStore
import com.duesoon.settings.SettingsRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.Instant

/** Đọc dữ liệu local và chỉ phát thông báo cho bài chưa hoàn thành trong 24 giờ. */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val assignments: AssignmentRepository,
    private val settings: SettingsRepository,
    private val notifications: NotificationHelper,
    private val tokens: TokenStore,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val token = tokens.token.first()
            if (token == null) {
                notifications.clearReminderNotifications()
                return Result.success()
            }
            notifications.createChannels()
            if (settings.settings.first().remindersEnabled && notifications.canNotifyReminders()) {
                val items = selectDueSoon(assignments.observeAssignments().first(), Instant.now(), ReminderScheduler.ZONE)
                // Dữ liệu Room có thể được giữ lại khi đăng xuất để không làm mất thay đổi offline.
                // Kiểm tra lần nữa nếu phiên/quyền/công tắc đổi trong lúc đọc dữ liệu.
                if (tokens.token.first() == token && settings.settings.first().remindersEnabled &&
                    notifications.canNotifyReminders()) {
                    notifications.showDueSoon(items)
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_NAME = "daily_reminder"
    }
}
