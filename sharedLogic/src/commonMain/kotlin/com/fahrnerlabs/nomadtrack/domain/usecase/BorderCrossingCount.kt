package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Counts real border-crossing events whose departure falls inside [window],
 * using the local calendar date in [zone]. The onboarding baseline marker is
 * not a crossing and is excluded.
 */
fun countBorderCrossings(
    crossings: List<BorderCrossing>,
    window: ClosedRange<LocalDate>,
    zone: TimeZone,
): Int = crossings.count { crossing ->
    crossing.source != CrossingSource.BASELINE &&
        crossing.departureAt.toLocalDateTime(zone).date in window
}
