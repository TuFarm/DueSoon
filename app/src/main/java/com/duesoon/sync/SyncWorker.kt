package com.duesoon.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Đồng bộ hai chiều giữa Room và server.
 *
 * TODO(Trí – tuần 3), thuật toán:
 * 1. PUSH: lấy `getPending()`; PENDING -> PUT /assignments/{id}; DELETED -> DELETE.
 *    Thành công -> markSynced / hardDelete. Thất bại -> giữ nguyên PENDING, trả về Result.retry().
 * 2. PULL: GET /assignments?since=lastSyncAt (lưu trong DataStore).
 *    Với mỗi item: nếu server.updatedAt > local.updatedAt -> ghi đè (bản mới hơn thắng).
 * 3. Lưu lastSyncAt = thời điểm bắt đầu pull.
 * 4. (Tuần 4) Bài mới của lớp -> gọi NotificationHelper.showNewClassAssignment() của Đăng.
 *
 * Inject thêm dependency bằng constructor (AssignmentDao, ApiService, ...).
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // TODO(Trí – tuần 3): cài đặt push + pull như mô tả ở trên.
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME_ONE_TIME = "sync_one_time"
        const val UNIQUE_NAME_PERIODIC = "sync_periodic"
    }
}
