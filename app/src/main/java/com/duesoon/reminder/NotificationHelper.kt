package com.duesoon.reminder

import android.content.Context
import com.duesoon.data.model.Assignment
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tạo channel và hiển thị notification. Bấm notification mở deep link
 * `duesoon://assignment/{id}`.
 *
 * Chữ ký các hàm dưới đây là HỢP ĐỒNG với Trí (SyncWorker gọi [showNewClassAssignment]),
 * đừng đổi tên/tham số nếu chưa báo nhóm.
 *
 * Owner: Đăng – tuần 3–4.
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Tạo các notification channel. Gọi một lần khi app khởi động. */
    fun createChannels() {
        TODO("Đăng – tuần 4: tạo CHANNEL_REMINDER và CHANNEL_CLASS")
    }

    /** Nhắc các bài sắp đến hạn (kết quả của selectDueSoon). */
    fun showDueSoon(assignments: List<Assignment>) {
        TODO("Đăng – tuần 4")
    }

    /** Báo có bài tập mới do lớp trưởng đăng. SyncWorker (Trí) gọi hàm này. */
    fun showNewClassAssignment(assignment: Assignment) {
        TODO("Đăng – tuần 3: bàn giao cho Trí")
    }

    companion object {
        const val CHANNEL_REMINDER = "reminder"
        const val CHANNEL_CLASS = "class_assignment"
        const val DEEP_LINK_ASSIGNMENT = "duesoon://assignment/"
    }
}
