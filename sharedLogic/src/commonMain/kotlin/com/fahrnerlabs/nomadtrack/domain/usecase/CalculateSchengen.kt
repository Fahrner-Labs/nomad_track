package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

const val SCHENGEN_WINDOW_DAYS = 180
const val SCHENGEN_THRESHOLD_DAYS = 90

/**
 * Schengen-area ISO 3166-1 alpha-2 codes — 29 official members (incl. Bulgaria and
 * Romania since 2024) plus the three microstates with de-facto open borders
 * (Monaco, San Marino, Vatican City). Andorra and Cyprus are intentionally excluded.
 */
val SCHENGEN_COUNTRIES: Set<String> = setOf(
    "AT", "BE", "BG", "CH", "CZ", "DE", "DK", "EE", "ES", "FI",
    "FR", "GR", "HR", "HU", "IS", "IT", "LI", "LT", "LU", "LV",
    "MC", "MT", "NL", "NO", "PL", "PT", "RO", "SE", "SI", "SK",
    "SM", "VA",
)

/**
 * Schengen 90/180 day counter.
 *
 * Counts the number of unique local calendar days within the trailing 180-day window
 * ending on [referenceDate] where the user had any physical presence in a Schengen
 * country. A border crossing on day D (e.g. DE → FR) only adds one day to the count,
 * because Schengen treats the area as a single zone — unlike per-country residency rules.
 */
fun calculateSchengenDays(
    stays: List<CountryStay>,
    referenceDate: LocalDate,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    now: Instant = Clock.System.now(),
    schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
): Int {
    val windowStart = referenceDate.minus(SCHENGEN_WINDOW_DAYS - 1, DateTimeUnit.DAY)
    val daysInWindow = mutableSetOf<LocalDate>()
    for (stay in stays) {
        if (stay.countryCode !in schengenCountries) continue
        val entryDate = stay.entryAt.toLocalDateTime(timeZone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(timeZone).date
        val start = maxOf(entryDate, windowStart)
        val end = minOf(exitDate, referenceDate)
        if (start > end) continue
        var date = start
        while (date <= end) {
            daysInWindow.add(date)
            date = date.plus(1, DateTimeUnit.DAY)
        }
    }
    return daysInWindow.size
}
