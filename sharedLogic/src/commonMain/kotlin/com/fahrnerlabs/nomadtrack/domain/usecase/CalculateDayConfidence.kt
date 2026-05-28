package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.DayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Per-day evidence scoring for a single stay. Phase 1 of the day-confidence
 * roadmap (see `docs/plans/05-day-confidence.md`) — uses only ping coverage
 * and document overlap. Smoothing across neighbor days arrives in Phase 2;
 * mock-location / GPS-accuracy multipliers and photo geotag matching arrive
 * in Phase 3.
 *
 * **Formula:**
 * ```
 *   pingFactor = coverageBuckets / 4    // 4 six-hour buckets per day
 *   docFactor  = max contribution of any evidence on this day
 *   score      = 0.8 * max(pingFactor, docFactor) + 0.2 * min(...)
 * ```
 * The asymmetric weighting deliberately rewards a single strong source (a day
 * with great pings *or* a passport stamp reaches HIGH on its own) while still
 * giving the both-present case the lift it needs to reach VERIFIED.
 *
 * **Document contributions vary by where in the stay the day falls** — a
 * boarding pass attached to the stay implies presence on the entry day, not
 * day 14. Passport stamps could be entry or exit so they contribute at both
 * ends. Hotel bookings and photos contribute uniformly across the stay
 * because our model doesn't (yet) carry per-document date ranges.
 *
 * @param stay the stay to evaluate; `countryCode`, `entryAt`, and `exitAt`
 *             define the date window and the country pings must match
 * @param pings any pings — only those whose `countryCode` matches and whose
 *             local date falls inside the window contribute
 * @param evidence evidence rows attached to this stay
 * @param tz time zone for day-bucket computation
 * @param now used as the effective exit for open stays
 */
fun calculateDayConfidence(
    stay: CountryStay,
    pings: List<LocationPing>,
    evidence: List<Evidence>,
    tz: TimeZone,
    now: Instant,
): List<DayConfidence> {
    val entryDate = stay.entryAt.toLocalDateTime(tz).date
    val exitDate = (stay.exitAt ?: now).toLocalDateTime(tz).date
    val effectiveExit = maxOf(entryDate, exitDate)

    val pingsByDay = pings
        .asSequence()
        .filter { it.countryCode == stay.countryCode }
        .groupBy { it.timestamp.toLocalDateTime(tz).date }

    val evidenceTypes = evidence.map { it.type }
    val days = mutableListOf<DayConfidence>()
    var date = entryDate
    while (date <= effectiveExit) {
        val dayPings = pingsByDay[date].orEmpty()
        val buckets = dayPings
            .map { it.timestamp.toLocalDateTime(tz).hour / HOURS_PER_BUCKET }
            .toSet()
        val coverage = buckets.size.coerceAtMost(BUCKETS_PER_DAY)
        val pingFactor = coverage.toDouble() / BUCKETS_PER_DAY

        val position = when {
            date == entryDate && date == effectiveExit -> DayPosition.BOUNDARY_BOTH
            date == entryDate -> DayPosition.ENTRY
            date == effectiveExit -> DayPosition.EXIT
            else -> DayPosition.INTERIOR
        }
        val overlapping = evidenceTypes.filter { contributionFor(it, position) > 0.0 }
        val docFactor = overlapping
            .maxOfOrNull { contributionFor(it, position) }
            ?: 0.0

        val hi = maxOf(pingFactor, docFactor)
        val lo = minOf(pingFactor, docFactor)
        val score = (PRIMARY_WEIGHT * hi + SECONDARY_WEIGHT * lo).coerceIn(0.0, 1.0)

        days += DayConfidence(
            date = date,
            score = score,
            band = scoreToBand(score),
            pingFactor = pingFactor,
            docFactor = docFactor,
            pingCount = dayPings.size,
            coverageBuckets = coverage,
            evidenceTypes = overlapping.toSet(),
        )
        date = date.plus(DatePeriod(days = 1))
    }
    return days
}

fun scoreToBand(score: Double): StayConfidence = when {
    score >= VERIFIED_THRESHOLD -> StayConfidence.VERIFIED
    score >= HIGH_THRESHOLD -> StayConfidence.HIGH
    score >= MEDIUM_THRESHOLD -> StayConfidence.MEDIUM
    else -> StayConfidence.LOW
}

private enum class DayPosition { ENTRY, EXIT, INTERIOR, BOUNDARY_BOTH }

private fun contributionFor(type: EvidenceType, position: DayPosition): Double = when (type) {
    // Stamps mark a border crossing — entry OR exit. We can't distinguish
    // which from the data we capture today, so they contribute fully at
    // both ends and weakly on interior days as general stay context.
    EvidenceType.PASSPORT_STAMP -> if (position == DayPosition.INTERIOR) 0.30 else 1.0

    // Boarding passes / flight bookings document the entry-day arrival.
    EvidenceType.BOARDING_PASS,
    EvidenceType.FLIGHT_BOOKING -> when (position) {
        DayPosition.ENTRY, DayPosition.BOUNDARY_BOTH -> 1.0
        else -> 0.30
    }

    // Hotel bookings and rentals cover the whole stay uniformly (the data
    // model doesn't carry per-booking date ranges yet — that's a future
    // schema change to scope properly with the "days I have receipts for"
    // distinction).
    EvidenceType.HOTEL_BOOKING -> 0.80

    // Train/bus tickets are typically arrival or intra-stay travel.
    EvidenceType.TRANSPORT_TICKET -> when (position) {
        DayPosition.ENTRY, DayPosition.BOUNDARY_BOTH -> 0.60
        else -> 0.40
    }

    // Weak signals — receipts and photos prove "you were somewhere in this
    // country at some point", which is still useful but doesn't pin a day.
    // Photo geotag matching arrives in Phase 3.
    EvidenceType.RECEIPT -> 0.40
    EvidenceType.PHOTO -> 0.40
    EvidenceType.OTHER -> 0.30
}

private const val HOURS_PER_BUCKET = 6
private const val BUCKETS_PER_DAY = 4
private const val PRIMARY_WEIGHT = 0.80
private const val SECONDARY_WEIGHT = 0.20
private const val VERIFIED_THRESHOLD = 0.80
private const val HIGH_THRESHOLD = 0.60
private const val MEDIUM_THRESHOLD = 0.40
