package com.duesoon.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Chạy mỗi ngày đúng giờ người dùng chọn trong Settings.
 *
 * TODO(Đăng – tuần 4):
 * 1. Đọc danh sách bài từ AssignmentRepository (inject qua constructor).
 * 2. Lọc bằng hàm thuần `selectDueSoon(items, now, zone)` (có unit test).
 * 3. Gọi NotificationHelper.showDueSoon().
 * Lập lịch bằng ReminderScheduler (PeriodicWorkRequest 1 ngày + setInitialDelay tới giờ nhắc).
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // TODO(Đăng – tuần 4)
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "daily_reminder"
    }
}
