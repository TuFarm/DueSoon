package com.duesoon.editor

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Múi giờ hiển thị chung của dự án. */
val DueSoonZone: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")

/** DatePicker chứa ngày UTC; lấy ngày địa phương để không bị lệch ngày khi mở lại. */
fun datePickerMillis(dueAt: Instant, zone: ZoneId = DueSoonZone): Long =
    dueAt.atZone(zone).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Ghép ngày DatePicker với giờ địa phương rồi lưu bằng Instant UTC. */
fun deadlineFromPicker(dateMillis: Long, hour: Int, minute: Int, zone: ZoneId = DueSoonZone): Instant =
    Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).toLocalDate()
        .atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()
