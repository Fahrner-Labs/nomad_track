package com.fahrnerlabs.nomadtrack.ui.util

import androidx.compose.runtime.Composable
import com.fahrnerlabs.nomadtrack.domain.model.localizedShortMonthName
import com.fahrnerlabs.nomadtrack.R
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import androidx.compose.ui.res.stringResource

// English fallback for platforms without ICU (iOS, until the port revives).
private val months = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

/** Localized 3-letter month name in the app language, English otherwise. */
private fun shortMonth(dt: LocalDateTime): String =
    localizedShortMonthName(dt.month.ordinal + 1) ?: months[dt.month.ordinal]

fun formatDayMonth(epochMs: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return formatDayMonth(dt)
}

fun formatDayMonth(dt: LocalDateTime): String {
    val day = dt.day.toString().padStart(2, '0')
    return "$day ${shortMonth(dt)}"
}

fun formatDayMonth(date: LocalDate): String =
    formatDayMonth(LocalDateTime(date, LocalTime(0, 0)))

/** Full date — "26 May 2026". Use this anywhere the year matters (validity, evidence timestamps). */
fun formatFullDate(epochMs: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return formatFullDate(dt)
}

fun formatFullDate(dt: LocalDateTime): String {
    val day = dt.day.toString().padStart(2, '0')
    return "$day ${shortMonth(dt)} ${dt.year}"
}

fun formatFullDate(date: LocalDate): String =
    formatFullDate(LocalDateTime(date, LocalTime(0, 0)))

/** "Mon, 14 Dec 2026" / "Mo., 14. Dez. 2026" — a day with its short localized weekday. */
fun formatWeekdayDate(date: LocalDate): String {
    val weekday = runCatching {
        java.time.DayOfWeek.of(date.dayOfWeek.ordinal + 1)
            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    }.getOrNull() ?: weekdayFallback[date.dayOfWeek.ordinal]
    return "$weekday, ${formatFullDate(date)}"
}

private val weekdayFallback = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** "12 Nov – 14 Nov 2026" for dates in the same year, otherwise both with the year; one day shows once. */
fun formatDateRange(start: LocalDate, end: LocalDate): String = when {
    start == end -> formatFullDate(start)
    start.year == end.year -> "${formatDayMonth(start)} – ${formatFullDate(end)}"
    else -> "${formatFullDate(start)} – ${formatFullDate(end)}"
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

/** "26 May 20:43" (optionally with seconds) — for diagnostics-style timestamps. */
fun formatDayMonthTime(
    epochMs: Long,
    zone: TimeZone = TimeZone.currentSystemDefault(),
    withSeconds: Boolean = false,
): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return "${formatDayMonth(dt)} ${formatTime(dt, withSeconds)}"
}

/** "26 May 2026 · 20:43" — full date plus time, for evidence rows and the like. */
fun formatFullDateTime(epochMs: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val dt = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(zone)
    return "${formatFullDate(dt)} · ${formatTime(dt, withSeconds = false)}"
}

private fun formatTime(dt: LocalDateTime, withSeconds: Boolean): String {
    val h = dt.hour.toString().padStart(2, '0')
    val m = dt.minute.toString().padStart(2, '0')
    return if (withSeconds) {
        val s = dt.second.toString().padStart(2, '0')
        "$h:$m:$s"
    } else {
        "$h:$m"
    }
}

/** "just now" / "5 min ago" / "3 h ago" / "2 d ago" — localised at composition. */
@Composable
fun formatRelativeMinutes(epochMs: Long, now: Long): String {
    val diffMin = ((now - epochMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1 -> stringResource(R.string.comp_just_now)
        diffMin < 60 -> stringResource(R.string.comp_min_ago, diffMin)
        diffMin < 60 * 24 -> stringResource(R.string.comp_hours_ago, diffMin / 60)
        else -> stringResource(R.string.comp_days_ago, diffMin / (60 * 24))
    }
}
