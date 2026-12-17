package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CountryTimeZones
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
import com.fahrnerlabs.nomadtrack.domain.model.expiryDate
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.model.visaRequiredFor
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * "What-if" over planned trips (plan 9, phase 2). Pure: it appends each planned
 * trip to the real stay list as a synthetic stay, re-runs the existing Schengen
 * and 183-day engines, and diffs against the real-only baseline. Nothing here
 * persists — synthetic stays exist only for the duration of the call, upholding
 * the wall (planned days never enter the stored counters or exports).
 */

/** How the projected Schengen 90/180 position moves once planned trips count. */
data class SchengenImpact(
    val baselinePeak: Int,
    val projectedPeak: Int,
    val limit: Int,
    /** First day the projected rolling-180 count exceeds [limit], or null. */
    val firstBreachDate: LocalDate?,
    /** Per-trip projected Schengen position after each planned Schengen trip. */
    val trips: List<TripSchengenImpact> = emptyList(),
) {
    val breaches: Boolean get() = firstBreachDate != null
}

/** The projected Schengen position on the last day of one planned trip. */
data class TripSchengenImpact(
    val tripId: Long,
    val countryCode: String,
    val projectedDays: Int,
    val limit: Int,
    val daysLeft: Int,
    val daysOver: Int,
    val firstBreachDate: LocalDate?,
    val level: StatusLevel,
)

/** Per-country 183-day position in the current tax year, with planned trips. */
data class ResidencyImpact(
    val countryCode: String,
    val baselineDays: Int,
    val projectedDays: Int,
    val threshold: Int,
    val level: StatusLevel = StatusLevel.NORMAL,
) {
    val crosses: Boolean get() = projectedDays >= threshold
    val daysLeft: Int get() = (threshold - 1) - projectedDays
}

enum class TripVisaStatus {
    /** Citizenship or freedom-of-movement — no visa is a relevant concept. */
    NO_VISA_NEEDED,

    /** A visa on file covers this country for the whole trip window. */
    COVERED,

    /** A visa is required and none on file covers the trip. */
    NEEDS_VISA,

    /**
     * Every visa on file for this country expires before the trip starts; the
     * match points at the latest-expiring one.
     */
    EXPIRES_BEFORE_TRIP,
}

data class TripVisaCheck(
    val tripId: Long,
    val countryCode: String,
    val status: TripVisaStatus,
    val visaId: Long? = null,
    val visaValidUntil: LocalDate? = null,
)

data class TripSimulation(
    /** Null when the user is Schengen-exempt (the rule doesn't apply to them). */
    val schengen: SchengenImpact?,
    val residency: List<ResidencyImpact>,
    val visas: List<TripVisaCheck>,
    /** Every trip projection that feeds the Trips screen's lines and loud element. */
    val projections: List<TripProjection> = emptyList(),
    /** Each overlapping pair of planned trips, once from each trip's point of view. */
    val overlaps: List<TripOverlap> = emptyList(),
) {
    val isEmpty: Boolean get() = schengen == null && residency.isEmpty() && visas.isEmpty()
}

/**
 * A pair of planned trips that share at least one calendar day. Both trips stay
 * in the plan; a shared day counts once, for the trip that starts later (ties
 * go to the later-saved trip, higher id). [thisTripDays] is the trip's counted
 * days after every overlap.
 */
data class TripOverlap(
    val tripId: Long,
    val otherTripId: Long,
    val otherCountryCode: String,
    val otherStartDate: LocalDate,
    val otherEndDate: LocalDate,
    val overlapStart: LocalDate,
    val overlapEnd: LocalDate,
    val overlapDays: Int,
    val thisTripCountsOverlap: Boolean,
    val thisTripDays: Int,
)

/**
 * Synthetic [CountryStay] for a planned trip. Marked [StaySource.MANUAL] so its
 * [com.fahrnerlabs.nomadtrack.domain.model.attributionZone] resolves to the
 * country zone — the same zone this conversion buckets the dates in, so the
 * engines attribute exactly [PlannedTrip.startDate]..[PlannedTrip.endDate].
 */
fun PlannedTrip.toSyntheticStay(): CountryStay = toSyntheticStay(startDate, endDate)

private fun PlannedTrip.toSyntheticStay(from: LocalDate, to: LocalDate): CountryStay {
    val zone = CountryTimeZones.zoneFor(countryCode)
    return CountryStay(
        id = 0L,
        countryCode = countryCode,
        entryAt = from.atStartOfDayIn(zone),
        exitAt = to.atStartOfDayIn(zone),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.LOW,
        notes = null,
        source = StaySource.MANUAL,
        tz = null,
    )
}

@Suppress("LongParameterList")
fun simulateTrips(
    realStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    visas: List<Visa>,
    citizenships: Set<String>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant = Clock.System.now(),
    thresholds: StatusThresholds = StatusThresholds.Default,
): TripSimulation {
    if (plannedTrips.isEmpty()) return TripSimulation(null, emptyList(), emptyList())

    val daysByTrip = assignPlannedDays(plannedTrips)
    val synthetic = effectiveSyntheticStays(plannedTrips, daysByTrip)
    val projectedStays = realStays + synthetic

    val schengen = schengenImpact(
        realStays, projectedStays, plannedTrips, citizenships, today, now, thresholds,
    )
    val residency = residencyImpact(
        realStays, projectedStays, plannedTrips, today, taxYearStartMonth, now, thresholds,
    )
    val visaChecks = plannedTrips.map { visaCheck(it, visas, citizenships) }
    val projections = buildTripProjections(
        realStays = realStays,
        plannedTrips = plannedTrips,
        daysByTrip = daysByTrip,
        schengen = schengen,
        residency = residency,
        visaChecks = visaChecks,
        today = today,
        taxYearStartMonth = taxYearStartMonth,
        now = now,
        thresholds = thresholds,
    )

    return TripSimulation(
        schengen = schengen,
        residency = residency,
        visas = visaChecks,
        projections = projections,
        overlaps = computeTripOverlaps(plannedTrips, daysByTrip),
    )
}

private fun assignPlannedDays(plannedTrips: List<PlannedTrip>): Map<Long, Set<LocalDate>> {
    val ordered = plannedTrips.sortedWith(compareBy<PlannedTrip> { it.startDate }.thenBy { it.id })
    val ownerByDay = mutableMapOf<LocalDate, Long>()
    for (trip in ordered) {
        var day = trip.startDate
        while (day <= trip.endDate) {
            ownerByDay[day] = trip.id
            day = day.plus(1, DateTimeUnit.DAY)
        }
    }
    val daysByTrip = ordered.associate { it.id to linkedSetOf<LocalDate>() }.toMutableMap()
    ownerByDay.forEach { (day, tripId) -> daysByTrip.getValue(tripId).add(day) }
    return daysByTrip
}

private fun effectiveSyntheticStays(
    plannedTrips: List<PlannedTrip>,
    daysByTrip: Map<Long, Set<LocalDate>> = assignPlannedDays(plannedTrips),
): List<CountryStay> = plannedTrips.flatMap { trip ->
    contiguousRanges(daysByTrip[trip.id].orEmpty().sorted()).map { (start, end) ->
        trip.toSyntheticStay(start, end)
    }
}

private fun contiguousRanges(days: List<LocalDate>): List<Pair<LocalDate, LocalDate>> {
    if (days.isEmpty()) return emptyList()
    val ranges = mutableListOf<Pair<LocalDate, LocalDate>>()
    var start = days.first()
    var previous = start
    for (day in days.drop(1)) {
        if (day == previous.plus(1, DateTimeUnit.DAY)) {
            previous = day
        } else {
            ranges += start to previous
            start = day
            previous = day
        }
    }
    ranges += start to previous
    return ranges
}

private fun computeTripOverlaps(
    plannedTrips: List<PlannedTrip>,
    daysByTrip: Map<Long, Set<LocalDate>>,
): List<TripOverlap> {
    val out = mutableListOf<TripOverlap>()
    for (i in plannedTrips.indices) {
        for (j in i + 1 until plannedTrips.size) {
            val a = plannedTrips[i]
            val b = plannedTrips[j]
            val start = maxOf(a.startDate, b.startDate)
            val end = minOf(a.endDate, b.endDate)
            if (start > end) continue
            val days = start.daysUntil(end).toInt() + 1
            val aIsLater = compareValuesBy(a, b, { it.startDate }, { it.id }) > 0
            out += TripOverlap(
                tripId = a.id,
                otherTripId = b.id,
                otherCountryCode = b.countryCode,
                otherStartDate = b.startDate,
                otherEndDate = b.endDate,
                overlapStart = start,
                overlapEnd = end,
                overlapDays = days,
                thisTripCountsOverlap = aIsLater,
                thisTripDays = daysByTrip[a.id]?.size ?: 0,
            )
            out += TripOverlap(
                tripId = b.id,
                otherTripId = a.id,
                otherCountryCode = a.countryCode,
                otherStartDate = a.startDate,
                otherEndDate = a.endDate,
                overlapStart = start,
                overlapEnd = end,
                overlapDays = days,
                thisTripCountsOverlap = !aIsLater,
                thisTripDays = daysByTrip[b.id]?.size ?: 0,
            )
        }
    }
    return out
}

private fun schengenImpact(
    realStays: List<CountryStay>,
    projectedStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    citizenships: Set<String>,
    today: LocalDate,
    now: Instant,
    thresholds: StatusThresholds,
): SchengenImpact? {
    if (isSchengenExempt(citizenships)) return null

    // Horizon: from today to the end of the last planned Schengen trip. The
    // rolling-180 peak for a fixed presence set is reached on some day ≤ the
    // last presence day, so this window is enough to find it.
    val lastSchengenEnd = plannedTrips
        .filter { it.countryCode in SCHENGEN_COUNTRIES }
        .maxOfOrNull { it.endDate }
        ?: return null // no planned Schengen presence → nothing new to project

    val horizonEnd = maxOf(lastSchengenEnd, today)
    val dayCount = today.daysUntil(horizonEnd)

    var baselinePeak = 0
    var projectedPeak = 0
    var firstBreach: LocalDate? = null
    for (i in 0..dayCount) {
        val d = today.plus(i, DateTimeUnit.DAY)
        baselinePeak = maxOf(baselinePeak, calculateSchengenDays(realStays, d, now))
        val projected = calculateSchengenDays(projectedStays, d, now)
        projectedPeak = maxOf(projectedPeak, projected)
        if (firstBreach == null && projected > SCHENGEN_THRESHOLD_DAYS) firstBreach = d
    }
    val tripImpacts = plannedTrips
        .filter { it.countryCode in SCHENGEN_COUNTRIES }
        .map { trip ->
            val projectedDays = calculateSchengenDays(projectedStays, trip.endDate, now)
            val daysOver = maxOf(0, projectedDays - SCHENGEN_THRESHOLD_DAYS)
            val level = statusLevel(
                StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, projectedDays),
                thresholds,
            )
            TripSchengenImpact(
                tripId = trip.id,
                countryCode = trip.countryCode,
                projectedDays = projectedDays,
                limit = SCHENGEN_THRESHOLD_DAYS,
                daysLeft = SCHENGEN_THRESHOLD_DAYS - projectedDays,
                daysOver = daysOver,
                firstBreachDate = if (daysOver > 0) firstDayOverLimit(projectedStays, trip, today, now) else null,
                level = level,
            )
        }
    return SchengenImpact(
        baselinePeak = baselinePeak,
        projectedPeak = projectedPeak,
        limit = SCHENGEN_THRESHOLD_DAYS,
        firstBreachDate = firstBreach,
        trips = tripImpacts,
    )
}

private fun firstDayOverLimit(
    projectedStays: List<CountryStay>,
    trip: PlannedTrip,
    today: LocalDate,
    now: Instant,
): LocalDate {
    val start = if (trip.endDate < today) trip.startDate else maxOf(today, trip.startDate)
    val end = maxOf(trip.endDate, start)
    var day = start
    while (day <= end) {
        if (calculateSchengenDays(projectedStays, day, now) > SCHENGEN_THRESHOLD_DAYS) return day
        day = day.plus(1, DateTimeUnit.DAY)
    }
    return trip.endDate
}

private fun residencyImpact(
    realStays: List<CountryStay>,
    projectedStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant,
    thresholds: StatusThresholds,
): List<ResidencyImpact> {
    val window = taxYearWindow(today, taxYearStartMonth)
    val baseline = calculateDaysInCountries(realStays, window, now)
    val projected = calculateDaysInCountries(projectedStays, window, now)
    // Only countries the planned trips actually touch — that's what the user is
    // asking about.
    return plannedTrips.map { it.countryCode }.distinct().map { code ->
        val projectedDays = projected[code] ?: 0
        ResidencyImpact(
            countryCode = code,
            baselineDays = baseline[code] ?: 0,
            projectedDays = projectedDays,
            threshold = RESIDENCY_THRESHOLD_DAYS,
            level = taxLimitStatusLevel(projectedDays, RESIDENCY_THRESHOLD_DAYS, thresholds),
        )
    }
}

@Suppress("LongParameterList")
private fun buildTripProjections(
    realStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    daysByTrip: Map<Long, Set<LocalDate>>,
    schengen: SchengenImpact?,
    residency: List<ResidencyImpact>,
    visaChecks: List<TripVisaCheck>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant,
    thresholds: StatusThresholds,
): List<TripProjection> {
    val schengenByTrip = schengen?.trips?.associateBy { it.tripId }.orEmpty()
    val visaByTrip = visaChecks.associateBy { it.tripId }
    val projections = mutableListOf<TripProjection>()
    plannedTrips.filter { it.endDate >= today }.forEach { trip ->
        visaByTrip[trip.id]?.takeIf { it.status != TripVisaStatus.NO_VISA_NEEDED }?.let { visa ->
            val level = when (visa.status) {
                TripVisaStatus.EXPIRES_BEFORE_TRIP -> StatusLevel.DANGER
                TripVisaStatus.NEEDS_VISA -> StatusLevel.WARNING
                TripVisaStatus.COVERED, TripVisaStatus.NO_VISA_NEEDED -> StatusLevel.NORMAL
            }
            projections += TripProjection.Visa(
                tripId = trip.id,
                countryCode = trip.countryCode,
                status = visa.status,
                visaId = visa.visaId,
                visaValidUntil = visa.visaValidUntil,
                tripStartDate = trip.startDate,
                daysUntilStart = today.daysUntil(trip.startDate),
                level = level,
            )
        }
        schengenByTrip[trip.id]?.let { impact ->
            projections += TripProjection.Schengen(
                tripId = trip.id,
                countryCode = trip.countryCode,
                projectedDays = impact.projectedDays,
                limit = impact.limit,
                daysLeft = impact.daysLeft,
                daysOver = impact.daysOver,
                level = impact.level,
                consequenceDate = impact.firstBreachDate ?: trip.endDate,
            )
        }
    }
    residency.filter { it.level.isLoud }.forEach { impact ->
        val anchor = residencyProjectionAnchor(
            impact = impact,
            plannedTrips = plannedTrips,
            daysByTrip = daysByTrip,
            realStays = realStays,
            today = today,
            taxYearStartMonth = taxYearStartMonth,
            now = now,
            thresholds = thresholds,
        )
        if (anchor != null) {
            projections += TripProjection.Residency(
                tripId = anchor.id,
                countryCode = impact.countryCode,
                projectedDays = impact.projectedDays,
                threshold = impact.threshold,
                daysLeft = impact.daysLeft,
                level = impact.level,
                consequenceDate = anchor.endDate,
            )
        }
    }
    return projections
}

@Suppress("LongParameterList")
private fun residencyProjectionAnchor(
    impact: ResidencyImpact,
    plannedTrips: List<PlannedTrip>,
    daysByTrip: Map<Long, Set<LocalDate>>,
    realStays: List<CountryStay>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant,
    thresholds: StatusThresholds,
): PlannedTrip? {
    // The plan didn't cause a limit that was already reached before any trip.
    if (impact.baselineDays >= impact.threshold) return null
    val countryTrips = plannedTrips
        .filter { it.countryCode == impact.countryCode && it.endDate >= today }
        .sortedWith(compareBy({ it.startDate }, { it.endDate }, { it.id }))
    if (countryTrips.isEmpty()) return null
    val window = taxYearWindow(today, taxYearStartMonth)
    var firstLoud: PlannedTrip? = null
    for (i in countryTrips.indices) {
        val prefixStays = realStays + effectiveSyntheticStays(countryTrips.take(i + 1), daysByTrip)
        val days = calculateDaysInCountries(prefixStays, window, now)[impact.countryCode] ?: 0
        if (days >= impact.threshold) return countryTrips[i]
        if (firstLoud == null && taxLimitStatusLevel(days, impact.threshold, thresholds).isLoud) {
            firstLoud = countryTrips[i]
        }
    }
    return firstLoud
}

private data class VisaMatch(val status: TripVisaStatus, val visa: Visa?)

private fun matchVisa(
    trip: PlannedTrip,
    visas: List<Visa>,
    citizenships: Set<String>,
): VisaMatch {
    if (!visaRequiredFor(trip.countryCode, citizenships)) {
        return VisaMatch(TripVisaStatus.NO_VISA_NEEDED, null)
    }
    val zone = CountryTimeZones.zoneFor(trip.countryCode)
    val start = trip.startDate.atStartOfDayIn(zone)
    val end = trip.endDate.atStartOfDayIn(zone)
    val countryVisas = visas.filter { it.covers(trip.countryCode) }
    val covering = countryVisas
        .filter { it.validFrom <= start && it.validUntil >= end }
        .maxByOrNull { it.validUntil }
    if (covering != null) return VisaMatch(TripVisaStatus.COVERED, covering)
    val latest = countryVisas.maxByOrNull { it.expiryDate }
    if (latest != null && countryVisas.all { it.expiryDate < trip.startDate }) {
        return VisaMatch(TripVisaStatus.EXPIRES_BEFORE_TRIP, latest)
    }
    return VisaMatch(TripVisaStatus.NEEDS_VISA, null)
}

private fun visaCheck(
    trip: PlannedTrip,
    visas: List<Visa>,
    citizenships: Set<String>,
): TripVisaCheck {
    val match = matchVisa(trip, visas, citizenships)
    return TripVisaCheck(
        tripId = trip.id,
        countryCode = trip.countryCode,
        status = match.status,
        visaId = match.visa?.id,
        visaValidUntil = match.visa?.expiryDate,
    )
}

/**
 * Whether [trip] needs a visa, has one that covers it, or needs none at all.
 * Shared by the what-if simulation and the trip-visa reminder scanner.
 * "Covered" requires a visa on file that spans the whole trip window — so a
 * visa expiring mid-trip reads as [TripVisaStatus.NEEDS_VISA], which is what
 * the user needs to act on. [TripVisaStatus.EXPIRES_BEFORE_TRIP] applies only
 * when every visa on file for the country expires before the trip starts, and
 * points at the latest-expiring one.
 */
fun tripVisaStatus(
    trip: PlannedTrip,
    visas: List<Visa>,
    citizenships: Set<String>,
): TripVisaStatus = matchVisa(trip, visas, citizenships).status
