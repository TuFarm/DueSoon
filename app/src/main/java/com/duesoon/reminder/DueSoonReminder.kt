package com.duesoon.reminder

import com.duesoon.data.model.Assignment
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Lấy bài chưa xong, chưa quá hạn, hạn nộp tối đa 24 giờ tiếp theo. */
fun selectDueSoon(items: List<Assignment>, now: Instant, zone: ZoneId): List<Assignment> {
    val end = now.atZone(zone).plusHours(24).toInstant()
    return items.filter { !it.completed && !it.dueAt.isBefore(now) && !it.dueAt.isAfter(end) }
        .sortedBy { it.dueAt }
}

/** Thời gian chờ tới lần nhắc tiếp theo theo giờ địa phương. */
fun reminderDelay(now: Instant, hour: Int, minute: Int, zone: ZoneId): Duration {
    val localNow = now.atZone(zone)
    var next = localNow.toLocalDate().atTime(hour, minute).atZone(zone)
    if (!next.toInstant().isAfter(now)) {
        next = localNow.toLocalDate().plusDays(1).atTime(hour, minute).atZone(zone)
    }
    return Duration.between(now, next.toInstant())
}
