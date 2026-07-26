package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The "get back under the limit" optimizer (plan 9, phase 4). Given a plan that
 * breaches a rule, it finds the smallest adjustment to a *single existing trip*
 * that clears the breach — because trimming the trip causing the excess is the
 * only thing that lowers the count (adding a new trip can't), and editing a trip
 * you already have is cheaper than inventing one.
 *
 * Every candidate is verified against the real [simulateTrips] engine, and the
 * search is a binary search over shorten-amount (clearing is monotonic in how
 * much you trim), so results are exact and cheap.
 *
 * Trimming frees a window that shows up as a tappable gap in the planner — the
 * natural place to slot a cheaper (e.g. non-Schengen) trip if you want one.
 */
enum class BreachRule { SCHENGEN, RESIDENCY }

sealed interface BreachFix {
    val tripId: Long
    val countryCode: String
    val rule: BreachRule

    /** Trim [days] off the end of the trip (new end [newEndDate]); clears [rule]. */
    data class Shorten(
        override val tripId: Long,
        override val countryCode: String,
        val days: Int,
        val newEndDate: LocalDate,
        override val rule: BreachRule,
    ) : BreachFix

    /** Only removing the trip entirely clears [rule]. */
    data class Remove(
        override val tripId: Long,
        override val countryCode: String,
        override val rule: BreachRule,
    ) : BreachFix
}

@Suppress("LongParameterList")
fun suggestBreachFixes(
    realStays: List<CountryStay>,
    plannedTrips: List<PlannedTrip>,
    visas: List<Visa>,
    citizenships: Set<String>,
    today: LocalDate,
    taxYearStartMonth: Int,
    now: Instant = Clock.System.now(),
): List<BreachFix> {
    if (plannedTrips.isEmpty()) return emptyList()

    fun simulate(trips: List<PlannedTrip>): TripSimulation =
        simulateTrips(realStays, trips, visas, citizenships, today, taxYearStartMonth, now)

    val baseline = simulate(plannedTrips)
    val fixes = mutableListOf<BreachFix>()

    if (baseline.schengen?.breaches == true) {
        val schengenTrips = plannedTrips.filter { it.countryCode in SCHENGEN_COUNTRIES }
        for (trip in schengenTrips) {
            minimalShorten(trip, plannedTrips) { simulate(it).schengen?.breaches != true }
                ?.let { fixes += it.toFix(trip, BreachRule.SCHENGEN) }
        }
    }

    for (impact in baseline.residency.filter { it.crosses }) {
        val countryTrips = plannedTrips.filter { it.countryCode == impact.countryCode }
        for (trip in countryTrips) {
            minimalShorten(trip, plannedTrips) { plan ->
                simulate(plan).residency.firstOrNull { it.countryCode == impact.countryCode }
                    ?.crosses != true
            }?.let { fixes += it.toFix(trip, BreachRule.RESIDENCY) }
        }
    }

    // Cheapest first (fewest days trimmed; a full Remove ranks by its length).
    return fixes.sortedBy { it.cost() }
}

/** Result of the search: the minimal number of days to trim off [trip]'s end. */
private data class ShortenAmount(val days: Int, val tripLength: Int, val newEnd: LocalDate)

private fun ShortenAmount.toFix(trip: PlannedTrip, rule: BreachRule): BreachFix =
    if (days >= tripLength) {
        BreachFix.Remove(trip.id, trip.countryCode, rule)
    } else {
        BreachFix.Shorten(trip.id, trip.countryCode, days, newEnd, rule)
    }

private fun BreachFix.cost(): Int = when (this) {
    is BreachFix.Shorten -> days
    is BreachFix.Remove -> Int.MAX_VALUE / 2 // full removal is the last resort
}

/**
 * Smallest d in 1..length such that shortening [trip] by d days clears the
 * breach (tested via [cleared]). Binary search: clearing is monotonic in d.
 * Returns null if even full removal doesn't clear it (some other trip breaches
 * on its own).
 */
private fun minimalShorten(
    trip: PlannedTrip,
    plan: List<PlannedTrip>,
    cleared: (List<PlannedTrip>) -> Boolean,
): ShortenAmount? {
    val length = trip.startDate.daysUntil(trip.endDate) + 1
    fun planShortenedBy(d: Int): List<PlannedTrip> = plan.mapNotNull {
        if (it.id != trip.id) {
            it
        } else if (d >= length) {
            null // fully removed
        } else {
            it.copy(endDate = it.endDate.minus(d, DateTimeUnit.DAY))
        }
    }
    if (!cleared(planShortenedBy(length))) return null // unfixable by this trip alone
    var lo = 1
    var hi = length
    while (lo < hi) {
        val mid = (lo + hi) / 2
        if (cleared(planShortenedBy(mid))) hi = mid else lo = mid + 1
    }
    val newEnd = if (lo >= length) trip.endDate else trip.endDate.minus(lo, DateTimeUnit.DAY)
    return ShortenAmount(days = lo, tripLength = length, newEnd = newEnd)
}
