package com.duesoon.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.duesoon.MainActivity
import com.duesoon.data.model.Assignment
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** Các thao tác thông báo phục vụ Cài đặt, có thể thay bằng fake khi kiểm thử. */
interface ReminderNotificationControls {
    fun createChannels()
    fun canNotifyReminders(): Boolean
    fun clearReminderNotifications()
    fun clearNotifications()
}

/** Tạo channel và chuyển notification thành deep link đến bài tập. */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderNotificationControls {
    /** Có thể gọi nhiều lần; không thay đổi cài đặt channel của người dùng. */
    override fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannels(listOf(
            NotificationChannel(CHANNEL_REMINDER, "Nhắc hạn nộp", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_CLASS, "Bài tập mới của lớp", NotificationManager.IMPORTANCE_DEFAULT),
        ))
    }

    /** Kiểm tra quyền trước khi gửi, kể cả nếu người dùng đã tắt thông báo ngoài app. */
    fun canNotify(): Boolean =
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Kiểm tra cả channel nhắc hạn, không nhầm với channel bài tập mới. */
    override fun canNotifyReminders(): Boolean = canNotifyChannel(CHANNEL_REMINDER)

    private fun canNotifyChannel(channel: String): Boolean {
        if (!canNotify()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Tắt nhắc hạn không được xóa thông báo bài tập mới của lớp. */
    override fun clearReminderNotifications() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.activeNotifications
            .filter { it.notification.channelId == CHANNEL_REMINDER }
            .forEach { manager.cancel(it.tag, it.id) }
    }

    /** Xóa các thông báo của app khi người dùng đăng xuất. */
    override fun clearNotifications() {
        NotificationManagerCompat.from(context).cancelAll()
    }

    fun showDueSoon(assignments: List<Assignment>) {
        assignments.forEach { assignment ->
            show(assignment, CHANNEL_REMINDER, "Sắp đến hạn: ${assignment.title}",
                "Hạn nộp: ${formatter.format(assignment.dueAt)}")
        }
    }

    /** Hợp đồng giữ nguyên cho SyncWorker của Trí. */
    fun showNewClassAssignment(assignment: Assignment) {
        show(assignment, CHANNEL_CLASS, "Bài tập mới: ${assignment.title}",
            assignment.courseName ?: "Hạn nộp: ${formatter.format(assignment.dueAt)}")
    }

    private fun show(assignment: Assignment, channel: String, title: String, body: String) {
        createChannels()
        if (!canNotifyChannel(channel)) return
        val uri = Uri.parse(DEEP_LINK_ASSIGNMENT + Uri.encode(assignment.id))
        val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try {
            // Tag khác nhau đảm bảo mỗi bài/kênh có notification riêng, không đụng hash id.
            NotificationManagerCompat.from(context).notify("$channel:${assignment.id}", 0, notification)
        } catch (_: SecurityException) {
            // Quyền có thể bị thu hồi giữa lúc kiểm tra và lúc gửi.
        }
    }

    companion object {
        const val CHANNEL_REMINDER = "reminder"
        const val CHANNEL_CLASS = "class_assignment"
        const val DEEP_LINK_ASSIGNMENT = "duesoon://assignment/"
        private val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ReminderScheduler.ZONE)
    }
}
