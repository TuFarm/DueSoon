package com.duesoon.navigation

import java.net.URI

/** Extracts the assignment ID from a notification link. */
internal fun assignmentIdFromDeepLink(link: String?): String? {
    if (link == null) return null
    val uri = runCatching { URI(link) }.getOrNull() ?: return null
    if (!uri.scheme.equals("duesoon", ignoreCase = true) ||
        !uri.host.equals("assignment", ignoreCase = true)
    ) return null

    val path = uri.rawPath ?: return null
    if (!path.startsWith("/") || path.length <= 1 || path.drop(1).contains('/')) return null
    return uri.path.drop(1).takeIf { it.isNotBlank() }
}
