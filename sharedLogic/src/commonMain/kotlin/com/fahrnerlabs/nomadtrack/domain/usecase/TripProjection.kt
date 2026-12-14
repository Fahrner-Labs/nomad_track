package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * One projected consequence of a Planned Trip, with the status level that drives
 * the Trips screen's loud-element selection. Projections never feed recorded days.
 */
sealed interface TripProjection {
    val level: StatusLevel
    val kind: StatusItemKind
    val consequenceDate: LocalDate
    val tripId: Long
    val countryCode: String

    data class Visa(
        override val tripId: Long,
        override val countryCode: String,
        val status: TripVisaStatus,
        val visaId: Long?,
        val visaValidUntil: LocalDate?,
        val tripStartDate: LocalDate,
        val daysUntilStart: Int,
        override val level: StatusLevel,
    ) : TripProjection {
        override val kind: StatusItemKind get() = StatusItemKind.DOCUMENT
        override val consequenceDate: LocalDate
            get() = if (status == TripVisaStatus.EXPIRES_BEFORE_TRIP) {
                visaValidUntil ?: tripStartDate
            } else {
                tripStartDate
            }
        val daysTooLate: Int
            get() = visaValidUntil?.daysUntil(tripStartDate) ?: 0
    }

    data class Schengen(
        override val tripId: Long,
        override val countryCode: String,
        val projectedDays: Int,
        val limit: Int,
        val daysLeft: Int,
        val daysOver: Int,
        override val level: StatusLevel,
        override val consequenceDate: LocalDate,
    ) : TripProjection {
        override val kind: StatusItemKind get() = StatusItemKind.LIMIT
    }

    data class Residency(
        override val tripId: Long,
        override val countryCode: String,
        val projectedDays: Int,
        val threshold: Int,
        val daysLeft: Int,
        override val level: StatusLevel,
        override val consequenceDate: LocalDate,
    ) : TripProjection {
        override val kind: StatusItemKind get() = StatusItemKind.LIMIT
    }
}

fun selectTripLoudElement(projections: Iterable<TripProjection>): TripProjection? {
    val loud = projections.filter { it.level.isLoud }
    if (loud.isEmpty()) return null
    return selectLoudElement(
        loud.map { StatusCandidate(it, it.level, it.kind, it.consequenceDate) },
    )?.item
}
