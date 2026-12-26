package com.duesoon.reminder

import com.duesoon.data.model.Assignment
import org.junit.Assert.*
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class DueSoonSelectorTest {
    private val now = Instant.parse("2026-12-20T00:00:00Z")
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    private fun item(id: String, seconds: Long, done: Boolean = false) =
        Assignment(id = id, title = id, dueAt = now.plusSeconds(seconds), completed = done)

    @Test fun selectsIncompleteWithin24HoursOnly() {
        val selected = selectDueSoon(listOf(
            item("later", 86401),
            item("due", 3600),
            item("same-deadline-completed", 3600, true),
            item("overdue", -1),
        ), now, zone)
        assertEquals(listOf("due"), selected.map { it.id })
    }

    @Test fun includesBoundaryAndSortsByDeadline() {
        val selected = selectDueSoon(listOf(item("24h", 86400), item("now", 0), item("1h", 3600)), now, zone)
        assertEquals(listOf("now", "1h", "24h"), selected.map { it.id })
    }

    @Test fun emptyOrCompletedReturnsEmpty() {
        assertTrue(selectDueSoon(emptyList(), now, zone).isEmpty())
        assertTrue(selectDueSoon(listOf(item("done", 0, true)), now, zone).isEmpty())
    }

    @Test fun reminderDelayBeforeChosenTime() {
        // 00:00 UTC = 07:00 giờ Việt Nam, nhắc 08:30.
        assertEquals(Duration.ofMinutes(90), reminderDelay(now, 8, 30, zone))
    }

    @Test fun reminderDelayAtChosenTimeRollsToTomorrow() {
        assertEquals(Duration.ofHours(24), reminderDelay(now, 7, 0, zone))
    }

    @Test fun reminderDelayAfterChosenTimeRollsToTomorrow() {
        assertEquals(Duration.ofHours(23), reminderDelay(now, 6, 0, zone))
    }
}
