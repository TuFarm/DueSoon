package com.duesoon.courses

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JoinCodeTest {

    @Test
    fun `normalizes lowercase and whitespace`() {
        assertEquals("DSA123", normalizeJoinCode(" dsa 123 "))
    }

    @Test
    fun `accepts six uppercase letters and digits`() {
        assertTrue(isValidJoinCode(normalizeJoinCode("a1b2c3")))
    }

    @Test
    fun `rejects invalid length and punctuation`() {
        assertFalse(isValidJoinCode(normalizeJoinCode("DSA12")))
        assertFalse(isValidJoinCode(normalizeJoinCode("DSA12!")))
    }
}
