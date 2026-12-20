package com.duesoon.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.duesoon.settings.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Đặt lịch duy nhất hằng ngày; không cần mạng do dữ liệu đọc từ Repository. */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager get() = WorkManager.getInstance(context)

    fun reschedule(settings: ReminderSettings) {
        if (!settings.remindersEnabled) {
            cancel()
            return
        }
        val delay = reminderDelay(Instant.now(), settings.hour, settings.minute, ZONE)
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            ReminderWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request,
        )
    }

    fun cancel() {
        workManager.cancelUniqueWork(ReminderWorker.UNIQUE_NAME)
        workManager.cancelUniqueWork(TEST_NAME)
    }

    /** Chạy kiểm thử ngay; không làm thay đổi lịch định kỳ. */
    fun runNow() {
        workManager.enqueueUniqueWork(
            TEST_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ReminderWorker>().build(),
        )
    }

    companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
        private const val TEST_NAME = "reminder_test_now"
    }
}
