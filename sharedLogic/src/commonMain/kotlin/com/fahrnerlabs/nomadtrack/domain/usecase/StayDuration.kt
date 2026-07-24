package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Inclusive count of calendar days a stay covers, bucketed in the stay's
 * attribution zone (§1.10 — reproducible regardless of the device's current
 * zone). For an open stay, [now] stands in for the exit date.
 *
 * Example: entry on Mar 15 and exit on Mar 25 → 11 days (Mar 15 through Mar 25
 * inclusive). This is the convention used in PDF/CSV exports and what the user
 * intuitively expects ("how many days was I there").
 *
 * Always returns at least 1 — a same-day stay still counts as one day.
 */
fun inclusiveStayDays(stay: CountryStay, now: Instant): Int {
    val zone = stay.attributionZone()
    val entryDate = stay.entryAt.toLocalDateTime(zone).date
    val effectiveExit = (stay.exitAt ?: now).toLocalDateTime(zone).date
    return (entryDate.daysUntil(effectiveExit) + 1).coerceAtLeast(1)
}
