package com.duesoon.editor

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class AssignmentValidatorTest {
    private val now = Instant.parse("2026-12-20T00:00:00Z")
    private val future = now.plusSeconds(3600)

    @Test fun blankOrWhitespaceTitleIsInvalid() {
        for (title in listOf("", "   ", "\t\n")) {
            val result = AssignmentValidator.validate(title, future, now)
            assertNotNull(result.titleError)
            assertFalse(result.isValid)
        }
    }

    @Test fun missingDueDateIsInvalid() {
        val result = AssignmentValidator.validate("Lab 4", null, now)
        assertNotNull(result.dueAtError)
        assertFalse(result.isValid)
    }

    @Test fun longTitleIsInvalid() {
        assertNotNull(AssignmentValidator.validate("a".repeat(101), future, now).titleError)
        assertTrue(AssignmentValidator.validate("a".repeat(100), future, now).isValid)
    }

    @Test fun unicodeTitleCountMatchesServerLimit() {
        val title = "😀".repeat(100)
        assertEquals(100, AssignmentValidator.titleLength(title))
        assertTrue(AssignmentValidator.validate(title, future, now).isValid)
        assertFalse(AssignmentValidator.validate(title + "😀", future, now).isValid)
    }

    @Test fun overdueIsWarningOnly() {
        val result = AssignmentValidator.validate("Lab 4", now.minusSeconds(1), now)
        assertNotNull(result.dueAtWarning)
        assertTrue(result.isValid)
    }

    @Test fun validTitleAndDeadlinePass() {
        val result = AssignmentValidator.validate("Lab 4", future, now)
        assertTrue(result.isValid)
        assertNull(result.dueAtWarning)
    }
}
