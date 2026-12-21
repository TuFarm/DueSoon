package com.duesoon.assignments

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AssignmentCardDueTest {

    // 2026-12-21T03:00:00Z = 21/12/2026 10:00 tại Asia/Ho_Chi_Minh (UTC+7)
    private val now: Instant = Instant.parse("2026-12-21T03:00:00Z")

    @Test
    fun `incomplete item in the past is OVERDUE`() {
        val info = resolveDueDisplay(
            dueAt = now.minus(Duration.ofHours(2)),
            completed = false,
            now = now,
        )

        assertEquals(DueUrgency.OVERDUE, info.urgency)
        assertEquals(DueCountdown.Overdue, info.countdown)
        assertEquals("21/12 08:00", info.formattedDeadline)
    }

    @Test
    fun `incomplete item within 24 hours is DUE_SOON in hours or minutes`() {
        val inHours = resolveDueDisplay(
            dueAt = now.plus(Duration.ofHours(8)),
            completed = false,
            now = now,
        )
        assertEquals(DueUrgency.DUE_SOON, inHours.urgency)
        assertEquals(DueCountdown.InHours(8), inHours.countdown)
        assertEquals("21/12 18:00", inHours.formattedDeadline)

        val inMinutes = resolveDueDisplay(
            dueAt = now.plus(Duration.ofMinutes(30)),
            completed = false,
            now = now,
        )
        assertEquals(DueUrgency.DUE_SOON, inMinutes.urgency)
        assertEquals(DueCountdown.InMinutes(30), inMinutes.countdown)
    }

    @Test
    fun `incomplete item beyond 24 hours is NORMAL in days`() {
        val info = resolveDueDisplay(
            dueAt = now.plus(Duration.ofDays(2)),
            completed = false,
            now = now,
        )

        assertEquals(DueUrgency.NORMAL, info.urgency)
        assertEquals(DueCountdown.InDays(2), info.countdown)
        assertEquals("23/12 10:00", info.formattedDeadline)
    }

    @Test
    fun `completed item mutes urgency even when deadline is past or within 24 hours`() {
        val info = resolveDueDisplay(
            dueAt = now.minus(Duration.ofHours(5)),
            completed = true,
            now = now,
        )

        assertEquals(DueUrgency.COMPLETED, info.urgency)
        assertEquals(DueCountdown.Completed, info.countdown)
    }
}
