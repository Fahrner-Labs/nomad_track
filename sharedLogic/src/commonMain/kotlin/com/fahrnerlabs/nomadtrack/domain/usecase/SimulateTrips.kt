package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CountryTimeZones
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.covers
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
) {
    val breaches: Boolean get() = firstBreachDate != null
}

/** Per-country 183-day position in the current tax year, with planned trips. */
data class ResidencyImpact(
    val countryCode: String,
    val baselineDays: Int,
    val projectedDays: Int,
    val threshold: Int,
) {
    val crosses: Boolean get() = projectedDays >= threshold
}

enum class TripVisaStatus {
    /** Citizenship or freedom-of-movement — no visa is a relevant concept. */
    NO_VISA_NEEDED,

    /** A visa on file covers this country for the whole trip window. */
    COVERED,

    /** A visa is required and none on file covers the trip. */
    NEEDS_VISA,
}

data class TripVisaCheck(
    val tripId: Long,
    val countryCode: String,
    val status: TripVisaStatus,
)

data class TripSimulation(
    /** Null when the user is Schengen-exempt (the rule doesn't apply to them). */
    val schengen: SchengenImpact?,
    val residency: List<ResidencyImpact>,
    val visas: List<TripVisaCheck>,
) {
    val isEmpty: Boolean get() = schengen == null && residency.isEmpty() && visas.isEmpty()
}

/**
 * Synthetic [CountryStay] for a planned trip. Marked [StaySource.MANUAL] so its
 * [com.fahrnerlabs.nomadtrack.domain.model.attributionZone] resolves to the
 * country zone — the same zone this conversion buckets the dates in, so the
 * engines attribute exactly [PlannedTrip.startDate]..[PlannedTrip.endDate].
 */
fun PlannedTrip.toSyntheticStay(): CountryStay {
    val zone = CountryTimeZones.zoneFor(countryCode)
    return CountryStay(
        id = 0L,
        countryCode = countryCode,
        entryAt = startDate.atStartOfDayIn(zone),
        exitAt = endDate.atStartOfDayIn(zone),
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
): TripSimulation {
    if (plannedTrips.isEmpty()) return TripSimulation(null, emptyList(), emptyList())

    val synthetic = plannedTrips.map { it.toSyntheticStay() }
    val projectedStays = realStays + synthetic

    val schengen = schengenImpact(realStays, projectedStays, plannedTrips, citizenships, today, now)
    val residency = residencyImpact(realStays, projectedStays, plannedTrips, today, taxYearStartMonth, now)
    val visaChecks = plannedTrips.map { visaCheck(it, visas, citizenships) }

    return TripSimulation(schengen = schengen, residency = residency, visas = visaChecks)
}

private fun schengenImpact(
    realStays: List<CountryStay>,
    projectedStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    citizenships: Set<String>,
    today: LocalDate,
    now: Instant,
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
    return SchengenImpact(
        baselinePeak = baselinePeak,
        projectedPeak = projectedPeak,
        limit = SCHENGEN_THRESHOLD_DAYS,
        firstBreachDate = firstBreach,
    )
}

private fun residencyImpact(
    realStays: List<CountryStay>,
    projectedStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant,
): List<ResidencyImpact> {
    val window = taxYearWindow(today, taxYearStartMonth)
    val baseline = calculateDaysInCountries(realStays, window, now)
    val projected = calculateDaysInCountries(projectedStays, window, now)
    // Only countries the planned trips actually touch — that's what the user is
    // asking about.
    return plannedTrips.map { it.countryCode }.distinct().map { code ->
        ResidencyImpact(
            countryCode = code,
            baselineDays = baseline[code] ?: 0,
            projectedDays = projected[code] ?: 0,
            threshold = RESIDENCY_THRESHOLD_DAYS,
        )
    }
}

private fun visaCheck(
    trip: PlannedTrip,
    visas: List<Visa>,
    citizenships: Set<String>,
): TripVisaCheck = TripVisaCheck(
    tripId = trip.id,
    countryCode = trip.countryCode,
    status = tripVisaStatus(trip, visas, citizenships),
)

/**
 * Whether [trip] needs a visa, has one that covers it, or needs none at all.
 * Shared by the what-if simulation and the trip-visa reminder scanner.
 * "Covered" requires a visa on file that spans the whole trip window — so a
 * visa expiring mid-trip reads as [TripVisaStatus.NEEDS_VISA], which is what
 * the user needs to act on.
 */
fun tripVisaStatus(
    trip: PlannedTrip,
    visas: List<Visa>,
    citizenships: Set<String>,
): TripVisaStatus {
    if (!visaRequiredFor(trip.countryCode, citizenships)) return TripVisaStatus.NO_VISA_NEEDED
    val zone = CountryTimeZones.zoneFor(trip.countryCode)
    val start = trip.startDate.atStartOfDayIn(zone)
    val end = trip.endDate.atStartOfDayIn(zone)
    val covered = visas.any {
        it.covers(trip.countryCode) && it.validFrom <= start && it.validUntil >= end
    }
    return if (covered) TripVisaStatus.COVERED else TripVisaStatus.NEEDS_VISA
}
