package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Detects when a planned trip has been "realized" — the trip has begun and there
 * is recorded presence in the same country over its dates (plan 9, phase 3b).
 * A realized trip is the moment a booking confirmation stops being *intent* and
 * becomes *corroboration of presence*, so its evidence may graduate onto the
 * recorded stay (suggest-and-confirm; the graduation itself lives in the app
 * layer). Pure and testable; nothing here mutates.
 */
data class TripStayMatch(
    val tripId: Long,
    /** A recorded stay in the same country whose dates overlap the trip. */
    val stayId: Long,
)

fun matchRealizedTrips(
    plannedTrips: List<PlannedTrip>,
    stays: List<CountryStay>,
    today: LocalDate,
    now: Instant,
): List<TripStayMatch> = plannedTrips.mapNotNull { trip ->
    if (trip.startDate > today) return@mapNotNull null // hasn't begun yet
    val stay = stays.firstOrNull { stayOverlapsTrip(it, trip, now) } ?: return@mapNotNull null
    TripStayMatch(tripId = trip.id, stayId = stay.id)
}

/** Same country, and the stay's day range overlaps the trip's day range. */
fun stayOverlapsTrip(stay: CountryStay, trip: PlannedTrip, now: Instant): Boolean {
    if (stay.countryCode != trip.countryCode) return false
    val zone = stay.attributionZone()
    val stayStart = stay.entryAt.toLocalDateTime(zone).date
    val stayEnd = (stay.exitAt ?: now).toLocalDateTime(zone).date
    return stayStart <= trip.endDate && stayEnd >= trip.startDate
}
