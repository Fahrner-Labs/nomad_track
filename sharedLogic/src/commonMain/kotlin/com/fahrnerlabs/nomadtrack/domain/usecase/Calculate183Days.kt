package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

const val RESIDENCY_THRESHOLD_DAYS = 183

/**
 * Day-presence counter for tax-residency rules.
 *
 * For each stay, clips the [entry, exit] interval to [window] (using `now` as the effective
 * exit for open stays), then counts inclusive local calendar days in [timeZone] and
 * accumulates per country code. Both endpoints count — a same-day cross-border move adds
 * one day to *each* country, matching how every "183-day" rule we care about scores
 * physical-presence days.
 */
fun calculateDaysInCountries(
    stays: List<CountryStay>,
    window: ClosedRange<LocalDate>,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    now: Instant = Clock.System.now(),
): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    for (stay in stays) {
        val entryDate = stay.entryAt.toLocalDateTime(timeZone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(timeZone).date
        val start = maxOf(entryDate, window.start)
        val end = minOf(exitDate, window.endInclusive)
        if (start > end) continue
        val days = start.daysUntil(end) + 1
        result.merge(stay.countryCode, days, Int::plus)
    }
    return result
}

fun calendarYearWindow(year: Int): ClosedRange<LocalDate> =
    LocalDate(year, 1, 1)..LocalDate(year, 12, 31)
