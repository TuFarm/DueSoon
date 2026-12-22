package com.duesoon.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AssignmentDeepLinkTest {
    @Test
    fun extractsAssignmentId() {
        assertEquals("a123", assignmentIdFromDeepLink("duesoon://assignment/a123"))
        assertEquals("a b", assignmentIdFromDeepLink("duesoon://assignment/a%20b"))
    }

    @Test
    fun ignoresOtherOrIncompleteLinks() {
        listOf(
            null,
            "duesoon://assignment/",
            "duesoon://assignment/a/b",
            "duesoon://course/a123",
            "https://assignment/a123",
            "not a link",
        ).forEach { assertNull(assignmentIdFromDeepLink(it)) }
    }
}
