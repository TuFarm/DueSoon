package com.duesoon.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import com.duesoon.settings.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Trừu tượng hóa các thao tác WorkManager để kiểm thử ViewModel. */
interface ReminderWorkScheduler {
    suspend fun ensureScheduled(settings: ReminderSettings)
    suspend fun reschedule(settings: ReminderSettings)
    suspend fun cancel()
    suspend fun runNow()
}

/** Đặt lịch duy nhất hằng ngày; không cần mạng do dữ liệu đọc từ Repository. */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderWorkScheduler {
    private val workManager get() = WorkManager.getInstance(context)

    /** Khôi phục lịch thiếu hoặc cũ, nhưng không đặt lại giờ khi chỉ mở Cài đặt. */
    override suspend fun ensureScheduled(settings: ReminderSettings) {
        if (!settings.remindersEnabled) {
            cancel()
            return
        }
        val current = workManager.getWorkInfosForUniqueWorkFlow(ReminderWorker.UNIQUE_NAME).first()
        if (current.none { !it.state.isFinished && scheduleTag(settings) in it.tags }) {
            reschedule(settings)
        }
    }

    override suspend fun reschedule(settings: ReminderSettings) {
        if (!settings.remindersEnabled) {
            cancel()
            return
        }
        val delay = reminderDelay(Instant.now(), settings.hour, settings.minute, ZONE)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .addTag(scheduleTag(settings))
            .build()
        workManager.enqueueUniquePeriodicWork(
            ReminderWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        ).await()
    }

    override suspend fun cancel() {
        workManager.cancelUniqueWork(ReminderWorker.UNIQUE_NAME).await()
        workManager.cancelUniqueWork(TEST_NAME).await()
    }

    /** Xác nhận yêu cầu đã được xếp hàng, không đồng nghĩa đã gửi được thông báo. */
    override suspend fun runNow() {
        workManager.enqueueUniqueWork(
            TEST_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ReminderWorker>().build(),
        ).await()
    }

    private fun scheduleTag(settings: ReminderSettings) = "reminder_time:${settings.hour}:${settings.minute}"

    companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        private const val TEST_NAME = "reminder_test_now"
    }
}
