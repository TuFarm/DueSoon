package com.duesoon.courses

import java.util.Locale

/** Removes whitespace and normalizes a join code to uppercase ASCII letters and digits. */
fun normalizeJoinCode(value: String): String =
    value.filterNot(Char::isWhitespace).uppercase(Locale.ROOT)

/** Returns whether [value] is a normalized six-character class join code. */
fun isValidJoinCode(value: String): Boolean =
    value.matches(Regex("[A-Z0-9]{6}"))
