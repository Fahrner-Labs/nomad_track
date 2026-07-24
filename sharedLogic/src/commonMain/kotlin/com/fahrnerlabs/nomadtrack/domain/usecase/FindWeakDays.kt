package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.WeakDayEntry
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Walks every stay overlapping `[windowStart, windowEnd]`, runs the day
 * scorer over each, and emits one [WeakDayEntry] for every LOW-band day
 * that falls inside the window. Day scoring uses the full stay window
 * (not the trimmed one) so neighbor smoothing has access to days outside
 * the cropped output range.
 *
 * The result is sorted newest-first so the OverviewScreen chip and the
 * dedicated WeakDays screen show the most recent issues first.
 *
 * Plan 7 commit 6: evidence is no longer pre-grouped by stayId — it's a
 * flat list, and the per-stay filter happens inside this function based
 * on (1) country match against the stay and (2) date overlap with the
 * stay's window. This is the same anchor model the database query
 * `selectByCountryAndDateRange` uses; doing the filter here lets callers
 * just pull all evidence once rather than running a query per stay.
 *
 * @param stays all stays in the database — the use case filters internally
 * @param pings any pings; only those whose country matches the stay being
 *              scored contribute to that stay's day scores
 * @param evidence all evidence rows (filtered per stay by country + date)
 * @param windowStart first day inclusive that should appear in results
 * @param windowEnd last day inclusive that should appear in results
 * @param now used as the effective exit for open stays
 */
fun findWeakDays(
    stays: List<CountryStay>,
    pings: List<LocationPing>,
    evidence: List<Evidence>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    now: Instant,
): List<WeakDayEntry> {
    if (windowEnd < windowStart) return emptyList()
    val results = mutableListOf<WeakDayEntry>()
    for (stay in stays) {
        // §1.10: day buckets live in the stay's attribution zone, not the
        // device's current zone — weak-day output must be reproducible.
        val zone = stay.attributionZone()
        val entryDate = stay.entryAt.toLocalDateTime(zone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
        if (exitDate < windowStart || entryDate > windowEnd) continue
        val stayEvidence = evidence.filter { it.appliesToStay(stay, now, zone) }
        val days = calculateDayConfidence(stay, pings, stayEvidence, now)
        for (day in days) {
            if (day.band != StayConfidence.LOW) continue
            if (day.date < windowStart || day.date > windowEnd) continue
            results += WeakDayEntry(
                date = day.date,
                stayId = stay.id,
                countryCode = stay.countryCode,
                score = day.score,
                band = day.band,
                pingFactor = day.pingFactor,
                docFactor = day.docFactor,
                pingCount = day.pingCount,
                coverageBuckets = day.coverageBuckets,
                evidenceTypes = day.evidenceTypes,
            )
        }
    }
    return results.sortedByDescending { it.date }
}

/**
 * Evidence applies to a stay when its country matches AND its date range
 * overlaps the stay's window. Crossing-attached evidence ([Evidence.crossingId]
 * non-null) belongs to a crossing event, not a stay, so it's excluded here.
 * Evidence without a [Evidence.countryCode] (orphaned by some other path)
 * is excluded — the migration backfilled country_code from the legacy
 * stay_id link, so this should be empty in practice.
 */
private fun Evidence.appliesToStay(stay: CountryStay, now: Instant, zone: TimeZone): Boolean {
    if (crossingId != null) return false
    val country = countryCode ?: return false
    if (country != stay.countryCode) return false
    val stayEnd = stay.exitAt ?: now
    if (startDate == null) return true
    // §1.8 + §1.10: dated evidence covers its WHOLE calendar day in the stay's
    // attribution zone. Comparing the day's START against an intra-day entry
    // instant used to drop receipts dated on the entry day.
    val startInstant = startDate.atStartOfDayIn(zone)
    val endInstant = (endDate ?: startDate).plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    return startInstant <= stayEnd && endInstant > stay.entryAt
}
