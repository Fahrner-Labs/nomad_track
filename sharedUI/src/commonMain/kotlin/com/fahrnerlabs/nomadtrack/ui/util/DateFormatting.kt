package com.fahrnerlabs.nomadtrack.ui.util

import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val months = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

fun formatDayMonth(epochMs: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return formatDayMonth(dt)
}

fun formatDayMonth(dt: LocalDateTime): String {
    val day = dt.dayOfMonth.toString().padStart(2, '0')
    val month = months[dt.monthNumber - 1]
    return "$day $month"
}

fun formatRelativeMinutes(epochMs: Long, now: Long): String {
    val diffMin = ((now - epochMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1 -> "just now"
        diffMin < 60 -> "$diffMin min ago"
        diffMin < 60 * 24 -> "${diffMin / 60} h ago"
        else -> "${diffMin / (60 * 24)} d ago"
    }
}
