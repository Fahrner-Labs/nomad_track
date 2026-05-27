package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Inclusive count of calendar days a stay covers in [timeZone]. For an open stay,
 * [now] stands in for the exit date.
 *
 * Example: entry on Mar 15 and exit on Mar 25 → 11 days (Mar 15 through Mar 25
 * inclusive). This is the convention used in PDF/CSV exports and what the user
 * intuitively expects ("how many days was I there").
 *
 * Always returns at least 1 — a same-day stay still counts as one day.
 */
fun inclusiveStayDays(
    entryAt: Instant,
    exitAt: Instant?,
    now: Instant,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): Int {
    val entryDate = entryAt.toLocalDateTime(timeZone).date
    val effectiveExit = (exitAt ?: now).toLocalDateTime(timeZone).date
    return (entryDate.daysUntil(effectiveExit) + 1).coerceAtLeast(1)
}
