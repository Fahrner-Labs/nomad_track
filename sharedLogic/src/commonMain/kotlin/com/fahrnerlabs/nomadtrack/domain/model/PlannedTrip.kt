package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * A future trip the user intends to take. Plan 9's wall: planned days are
 * speculation and never enter the historical counters, exports, or the ping
 * integrity chain — they exist only to power forward-looking projections and
 * the what-if planner. Dates are [LocalDate] (date-granular, no timezone): a
 * plan has no pings and no attribution zone.
 */
data class PlannedTrip(
    val id: Long,
    val countryCode: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: PlannedTripStatus,
    val notes: String?,
    val createdAt: Instant,
)

enum class PlannedTripStatus {
    /** A maybe — no booking on file yet. */
    TENTATIVE,

    /** Confirmed, typically because a booking confirmation is attached. Lets
     *  projections later offer a "booked only" view. */
    BOOKED;

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDbValue(value: String): PlannedTripStatus = when (value.lowercase()) {
            "booked" -> BOOKED
            else -> TENTATIVE
        }
    }
}

/**
 * Evidence attached to a planned trip (booking confirmations, itineraries).
 * Reuses [EvidenceType] — a booking is [EvidenceType.LODGING]. While the trip
 * is future this is evidence of *intent*; if the trip is later realized as a
 * recorded stay the same file can graduate to presence corroboration
 * (plan 9, phase 2/3).
 */
data class PlannedTripEvidence(
    val id: Long,
    val plannedTripId: Long,
    val type: EvidenceType,
    val filePath: String,
    val createdAt: Instant,
)
