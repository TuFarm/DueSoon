package com.duesoon.settings

import org.junit.Assert.*
import org.junit.Test

/** Quyền nhắc phải thuộc phiên đã bật cài đặt. */
class ReminderSessionTest {
    @Test fun sameSessionKeepsReminderEnabled() {
        val token = "sample-session-a"
        val key = reminderSessionKey(token)
        assertNotNull(key)
        assertNotEquals(token, key)
        assertTrue(reminderEnabledForSession(true, key, token))
    }

    @Test fun signedOutOrNewSessionCannotUseOldReminderSetting() {
        val key = reminderSessionKey("sample-session-a")
        assertFalse(reminderEnabledForSession(true, key, null))
        assertFalse(reminderEnabledForSession(true, key, "sample-session-b"))
    }

    @Test fun legacyOrDisabledSettingRequiresExplicitEnable() {
        val token = "sample-session-a"
        assertFalse(reminderEnabledForSession(true, null, token))
        assertFalse(reminderEnabledForSession(false, reminderSessionKey(token), token))
        assertFalse(reminderEnabledForSession(true, null, null))
    }
}
