package com.fahrnerlabs.nomadtrack.ui.util

private const val REGIONAL_INDICATOR_OFFSET = 0x1F1E6 - 'A'.code

fun countryCodeToFlag(isoAlpha2: String): String {
    if (isoAlpha2.length != 2) return "🏳"
    val upper = isoAlpha2.uppercase()
    if (!upper.all { it in 'A'..'Z' }) return "🏳"
    val first = upper[0].code + REGIONAL_INDICATOR_OFFSET
    val second = upper[1].code + REGIONAL_INDICATOR_OFFSET
    return buildString {
        appendCodePoint(first)
        appendCodePoint(second)
    }
}

private fun StringBuilder.appendCodePoint(codePoint: Int): StringBuilder {
    if (codePoint < 0x10000) {
        append(codePoint.toChar())
    } else {
        val offset = codePoint - 0x10000
        append((0xD800 + (offset ushr 10)).toChar())
        append((0xDC00 + (offset and 0x3FF)).toChar())
    }
    return this
}
