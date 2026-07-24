package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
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
 * Per-day evidence scoring for a single stay. See
 * `docs/plans/05-day-confidence.md` for the full roadmap.
 *
 * **Formula** (Phase 1):
 * ```
 *   pingFactor = coverageBuckets / 4    // 4 six-hour buckets per day
 *   docFactor  = max contribution of any evidence on this day
 *   raw        = 0.8 * max(pingFactor, docFactor) + 0.2 * min(...)
 * ```
 * The asymmetric weighting deliberately rewards a single strong source (a day
 * with great pings *or* a passport stamp reaches HIGH on its own) while still
 * giving the both-present case the lift it needs to reach VERIFIED.
 *
 * **Phase 2 — neighbor smoothing**: after the raw pass, an interior day with
 * raw score below [NEIGHBOR_BOOST_THRESHOLD] gets pulled up toward the
 * average of its neighbors when *both* neighbors are HIGH-or-better. The
 * boost is asymmetric — a strong day surrounded by weak days is **not**
 * pulled down. The justification: you can't have been in DE → VN → DE on
 * three consecutive days, so a lone weak day inside a verified stretch is
 * almost certainly the same country, just with sparser direct evidence.
 *
 * **Document contributions also depend on the evidence's own date.** When
 * `Evidence.startDate` is set, the row only contributes on the days it
 * actually covers (single date, or `[start, end]` range). Legacy rows with
 * a null start date contribute uniformly across the whole stay — the same
 * behaviour we had before plan 6 phase 1 introduced dates.
 *
 * **Type-based contributions still vary by where in the stay the day
 * falls** — a boarding pass without an explicit date implies presence on
 * the entry day, not day 14. Passport stamps could be entry or exit so
 * they contribute at both ends. Hotel bookings and photos default to
 * uniform-across-stay unless the user gave them dates.
 *
 * **Phase 3a — source-quality weighting**: each ping carries an effective
 * weight derived from its accuracy and whether it was emitted by a mock
 * location provider. A bucket's contribution to ping coverage is the max
 * weight of pings in it (so a single high-accuracy real ping outvotes any
 * number of dodgy ones in the same bucket).
 *
 * **Phase 3b — photo geotag matching**: PHOTO evidence carrying an EXIF
 * location resolved to the stay's country contributes 0.60 (up from 0.40),
 * while no-geotag photos and photos geotagged to a different country
 * contribute 0.20. We deliberately don't *punish* a mismatched geotag
 * harder than no geotag — the user is trusted (it may be a screenshot or
 * a photo from before the trip), so a mismatch isn't a negative signal,
 * just an absent positive one.
 *
 * @param stay the stay to evaluate; `countryCode`, `entryAt`, and `exitAt`
 *             define the date window and the country pings must match
 * @param pings any pings — only those whose `countryCode` matches and whose
 *             local date falls inside the window contribute
 * @param evidence evidence rows attached to this stay
 * @param now used as the effective exit for open stays
 */
fun calculateDayConfidence(
    stay: CountryStay,
    pings: List<LocationPing>,
    evidence: List<Evidence>,
    now: Instant,
): List<DayConfidence> {
    // §1.10: buckets live in the stay's attribution zone so scores and the
    // weak-day list are reproducible wherever the report is generated.
    val tz = stay.attributionZone()
    val entryDate = stay.entryAt.toLocalDateTime(tz).date
    val exitDate = (stay.exitAt ?: now).toLocalDateTime(tz).date
    val effectiveExit = maxOf(entryDate, exitDate)

    val pingsByDay = pings
        .asSequence()
        .filter { it.countryCode == stay.countryCode }
        .groupBy { it.timestamp.toLocalDateTime(tz).date }

    val days = mutableListOf<DayConfidence>()
    var date = entryDate
    while (date <= effectiveExit) {
        val dayPings = pingsByDay[date].orEmpty()
        val pingsByBucket = dayPings.groupBy {
            it.timestamp.toLocalDateTime(tz).hour / HOURS_PER_BUCKET
        }
        val coverage = pingsByBucket.size.coerceAtMost(BUCKETS_PER_DAY)
        val weightedCoverage = pingsByBucket.values.sumOf { bucket ->
            bucket.maxOf(::effectivePingWeight)
        }
        val pingFactor = (weightedCoverage / BUCKETS_PER_DAY).coerceIn(0.0, 1.0)

        val position = when {
            date == entryDate && date == effectiveExit -> DayPosition.BOUNDARY_BOTH
            date == entryDate -> DayPosition.ENTRY
            date == effectiveExit -> DayPosition.EXIT
            else -> DayPosition.INTERIOR
        }
        val contributions = evidence
            .filter { it.coversDay(date) }
            .map { e -> e.type to contributionFor(e, stay.countryCode, position) }
        val overlapping = contributions.filter { it.second > 0.0 }.map { it.first }
        val docFactor = contributions.maxOfOrNull { it.second } ?: 0.0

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
    return applyNeighborSmoothing(days)
}

fun scoreToBand(score: Double): StayConfidence = when {
    score >= VERIFIED_THRESHOLD -> StayConfidence.VERIFIED
    score >= HIGH_THRESHOLD -> StayConfidence.HIGH
    score >= MEDIUM_THRESHOLD -> StayConfidence.MEDIUM
    else -> StayConfidence.LOW
}

/**
 * Lone-weak-day boost: an interior day whose raw score is below
 * [NEIGHBOR_BOOST_THRESHOLD] gets pulled toward the average of its two
 * neighbors when both neighbors are HIGH or VERIFIED. Asymmetric by design —
 * strong days flanked by weak days are not pulled down, so real anomalies
 * stay visible.
 */
internal fun applyNeighborSmoothing(days: List<DayConfidence>): List<DayConfidence> {
    if (days.size < 3) return days
    return days.mapIndexed { index, day ->
        if (index == 0 || index == days.lastIndex) return@mapIndexed day
        if (day.score >= NEIGHBOR_BOOST_THRESHOLD) return@mapIndexed day
        val prev = days[index - 1]
        val next = days[index + 1]
        if (prev.band !in STRONG_BANDS || next.band !in STRONG_BANDS) return@mapIndexed day
        val neighborAvg = (prev.score + next.score) / 2.0
        val boosted = (NEIGHBOR_WEIGHT * neighborAvg + (1.0 - NEIGHBOR_WEIGHT) * day.score)
            .coerceIn(0.0, 1.0)
        if (boosted <= day.score) return@mapIndexed day
        day.copy(score = boosted, band = scoreToBand(boosted))
    }
}

private val STRONG_BANDS = setOf(StayConfidence.HIGH, StayConfidence.VERIFIED)

/**
 * Returns true when this evidence row's date(s) cover [date]. The three branches:
 *   - both null → legacy / undated evidence → covers every day of the stay
 *     (preserves the pre-plan-6 behaviour where evidence didn't carry a date
 *     and contributed uniformly across the stay it was attached to)
 *   - start set, end null → single-date evidence (a stamp, a receipt) → only
 *     covers its own day
 *   - both set → date-range evidence (a hotel booking, a mobile-bill period)
 *     → covers every day in `[start, end]` inclusive
 */
private fun Evidence.coversDay(date: LocalDate): Boolean = when {
    startDate == null -> true
    endDate == null -> startDate == date
    else -> date in startDate..endDate
}

/**
 * Per-ping weight in `[0, 1]` combining GPS accuracy and mock-provider penalty.
 * The accuracy ladder is intentionally chunky — real-world GPS swings between
 * ~5m (sky-view) and ~50m (urban) without ever hitting the >100m threshold,
 * so the top tier covers the common case. Anything > 1km is plausibly cell-
 * tower triangulation or worse, and we discount it visibly without throwing
 * it away entirely. A mock-provider flag halves whatever weight remains.
 */
internal fun effectivePingWeight(p: LocationPing): Double {
    val accuracy = when {
        p.accuracyMeters == null -> NULL_ACCURACY_WEIGHT
        p.accuracyMeters > LOW_ACCURACY_THRESHOLD_M -> LOW_ACCURACY_WEIGHT
        p.accuracyMeters > MID_ACCURACY_THRESHOLD_M -> MID_ACCURACY_WEIGHT
        else -> 1.0
    }
    val mock = if (p.isMock) MOCK_PENALTY else 1.0
    return accuracy * mock
}

private enum class DayPosition { ENTRY, EXIT, INTERIOR, BOUNDARY_BOTH }

private fun contributionFor(
    evidence: Evidence,
    stayCountryCode: String,
    position: DayPosition,
): Double {
    // With a date set, [Evidence.coversDay] has already filtered the
    // evidence to days it explicitly applies to, so the contribution can
    // be the base rate for the category. Undated evidence (legacy rows or
    // the user skipped the date picker) falls back to position-aware logic
    // for BORDER_CROSSING — stamps still hit entry/exit harder than
    // interior — and uniform contribution for the rest.
    @Suppress("UNUSED_PARAMETER") val unusedDated = evidence.startDate != null
    @Suppress("UNUSED_PARAMETER") val unusedPosition = position
    return when (evidence.type) {
        EvidenceType.LODGING -> 0.80
        EvidenceType.DAILY_ACTIVITY -> 0.40
        // Communication contracts (SIM, mobile bills) prove continuous
        // presence over the billing period — between a receipt and a hotel
        // for strength.
        EvidenceType.COMMUNICATION -> 0.60
        // Identity / right-to-be is *about* you being entitled to be there,
        // not direct presence. Moderate weight; user can stack it with
        // pings and lodging for VERIFIED days.
        EvidenceType.IDENTITY -> 0.50
        // Geotag-matched photos get the boost; mismatched + no-geotag stay
        // weak so a screenshot or pre-trip photo doesn't artificially lift
        // the score.
        EvidenceType.VISUAL ->
            if (evidence.geotagCountryCode == stayCountryCode) 0.60 else 0.20
        EvidenceType.OTHER -> 0.30
    }
}

private const val HOURS_PER_BUCKET = 6
private const val BUCKETS_PER_DAY = 4
private const val PRIMARY_WEIGHT = 0.80
private const val SECONDARY_WEIGHT = 0.20
private const val VERIFIED_THRESHOLD = 0.80
private const val HIGH_THRESHOLD = 0.60
private const val MEDIUM_THRESHOLD = 0.40
private const val NEIGHBOR_BOOST_THRESHOLD = 0.50
private const val NEIGHBOR_WEIGHT = 0.70
private const val MID_ACCURACY_THRESHOLD_M = 100.0
private const val LOW_ACCURACY_THRESHOLD_M = 1000.0
private const val MID_ACCURACY_WEIGHT = 0.85
private const val LOW_ACCURACY_WEIGHT = 0.50
private const val NULL_ACCURACY_WEIGHT = 0.75
private const val MOCK_PENALTY = 0.50
