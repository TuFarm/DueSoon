package com.duesoon.settings

import java.security.MessageDigest
import java.util.Base64

/** Chỉ lưu dấu vân tay của token, không lưu bản sao token trong DataStore nhắc nhở. */
internal fun reminderSessionKey(token: String?): String? = token?.takeIf { it.isNotBlank() }?.let {
    Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(it.toByteArray(Charsets.UTF_8)))
}

/** Cài đặt cũ chưa có dấu vân tay phải bật lại một lần sau cập nhật. */
internal fun reminderEnabledForSession(enabled: Boolean, savedKey: String?, token: String?): Boolean =
    enabled && savedKey != null && savedKey == reminderSessionKey(token)
