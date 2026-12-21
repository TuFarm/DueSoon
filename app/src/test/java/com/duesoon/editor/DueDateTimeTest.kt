package com.duesoon.editor

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class DueDateTimeTest {
    @Test fun `Vietnam midnight converts to previous UTC day`() {
        val date = Instant.parse("2026-12-21T00:00:00Z").toEpochMilli()
        assertEquals(Instant.parse("2026-12-20T17:15:00Z"), deadlineFromPicker(date, 0, 15))
    }

    @Test fun `reopening deadline restores selected local calendar day`() {
        val deadline = Instant.parse("2026-12-20T17:15:00Z")
        assertEquals(Instant.parse("2026-12-21T00:00:00Z").toEpochMilli(), datePickerMillis(deadline))
    }
}
