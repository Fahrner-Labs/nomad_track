package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.WeakDayEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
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
 * @param stays all stays in the database — the use case filters internally
 * @param pings any pings; only those whose country matches the stay being
 *              scored contribute to that stay's day scores
 * @param evidenceByStayId pre-grouped evidence keyed by stay id; missing
 *              keys are treated as empty
 * @param windowStart first day inclusive that should appear in results
 * @param windowEnd last day inclusive that should appear in results
 * @param tz time zone for day-bucket computation
 * @param now used as the effective exit for open stays
 */
fun findWeakDays(
    stays: List<CountryStay>,
    pings: List<LocationPing>,
    evidenceByStayId: Map<Long, List<Evidence>>,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    tz: TimeZone,
    now: Instant,
): List<WeakDayEntry> {
    if (windowEnd < windowStart) return emptyList()
    val results = mutableListOf<WeakDayEntry>()
    for (stay in stays) {
        val entryDate = stay.entryAt.toLocalDateTime(tz).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(tz).date
        if (exitDate < windowStart || entryDate > windowEnd) continue
        val evidence = evidenceByStayId[stay.id].orEmpty()
        val days = calculateDayConfidence(stay, pings, evidence, tz, now)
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
