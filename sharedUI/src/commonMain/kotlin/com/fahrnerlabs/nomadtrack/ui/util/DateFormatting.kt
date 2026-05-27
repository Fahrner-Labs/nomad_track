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
    val day = dt.day.toString().padStart(2, '0')
    val month = months[dt.month.ordinal]
    return "$day $month"
}

/** Full date — "26 May 2026". Use this anywhere the year matters (validity, evidence timestamps). */
fun formatFullDate(epochMs: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return formatFullDate(dt)
}

fun formatFullDate(dt: LocalDateTime): String {
    val day = dt.day.toString().padStart(2, '0')
    val month = months[dt.month.ordinal]
    return "$day $month ${dt.year}"
}

/** "26 May – 14 Jun 2026" when both fall in the same year, otherwise full both sides. */
fun formatDateRange(
    startEpochMs: Long,
    endEpochMs: Long?,
    zone: TimeZone = TimeZone.currentSystemDefault(),
    nowLabel: String = "now",
): String {
    val start = Instant.fromEpochMilliseconds(startEpochMs).toLocalDateTime(zone)
    val end = endEpochMs?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(zone) }
    if (end == null) return "${formatDayMonth(start)} – $nowLabel"
    return if (start.year == end.year) {
        "${formatDayMonth(start)} – ${formatDayMonth(end)} ${end.year}"
    } else {
        "${formatFullDate(start)} – ${formatFullDate(end)}"
    }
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
