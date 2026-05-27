package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.until
import kotlin.time.Instant

/**
 * A contiguous run of calendar days with no stay covering them AND no geocoded
 * ping captured. Inclusive on both ends — a single uncovered day is a gap of
 * [startDate] == [endDate].
 */
data class Gap(
    val startDate: LocalDate,
    val endDate: LocalDate,
) {
    val dayCount: Int get() = startDate.until(endDate, DateTimeUnit.DAY).toInt() + 1
}

/**
 * Find unfilled days in the inclusive [range]. A day is "filled" when:
 *   - any stay's [entryAt..effectiveExit] (inclusive in [timeZone]) covers it, OR
 *   - any geocoded [pings] (`countryCode != null`) lands on that day.
 *
 * Returns gaps in chronological order (earliest first), each merged from
 * consecutive uncovered days. Pure — no IO, fully unit-testable.
 *
 * Open stays use [now] as their effective exit date.
 */
fun detectGaps(
    stays: List<CountryStay>,
    pings: List<LocationPing>,
    range: ClosedRange<LocalDate>,
    timeZone: TimeZone,
    now: Instant,
): List<Gap> {
    if (range.start > range.endInclusive) return emptyList()

    val covered = HashSet<LocalDate>()
    for (ping in pings) {
        if (ping.countryCode == null) continue
        val day = ping.timestamp.toLocalDateTime(timeZone).date
        if (day in range) covered += day
    }
    for (stay in stays) {
        val entry = stay.entryAt.toLocalDateTime(timeZone).date
        val effectiveExit = (stay.exitAt ?: now).toLocalDateTime(timeZone).date
        var day = if (entry < range.start) range.start else entry
        val upTo = if (effectiveExit > range.endInclusive) range.endInclusive else effectiveExit
        while (day <= upTo) {
            covered += day
            day = day.plus(1, DateTimeUnit.DAY)
        }
    }

    val gaps = mutableListOf<Gap>()
    var currentStart: LocalDate? = null
    var day = range.start
    while (day <= range.endInclusive) {
        if (day !in covered) {
            if (currentStart == null) currentStart = day
        } else if (currentStart != null) {
            gaps += Gap(currentStart, day.minus(1, DateTimeUnit.DAY))
            currentStart = null
        }
        day = day.plus(1, DateTimeUnit.DAY)
    }
    currentStart?.let { gaps += Gap(it, range.endInclusive) }

    return gaps
}
