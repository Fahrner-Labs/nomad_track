package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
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
    now: Instant = Clock.System.now(),
    schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
): Int {
    val windowStart = referenceDate.minus(SCHENGEN_WINDOW_DAYS - 1, DateTimeUnit.DAY)
    val daysInWindow = mutableSetOf<LocalDate>()
    for (stay in stays) {
        if (stay.countryCode !in schengenCountries) continue
        // §1.10: bucket in the stay's attribution zone for reproducible counts.
        val zone = stay.attributionZone()
        val entryDate = stay.entryAt.toLocalDateTime(zone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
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

/**
 * The earliest dates a user could re-enter Schengen given the prior 180-day window.
 * Both fields are forward-walking searches; they return [referenceDate] when the
 * user already has the corresponding headroom available today.
 *
 *   - [earliestReentry]: first date E where the 180-day window ending on E (which
 *     includes E itself as one presence day) contains ≤ 90 days — i.e. prior
 *     presence in [E-179, E-1] is ≤ 89. Sufficient for a 1-day stay.
 *   - [fullAllowance]: first date the user could enter and stay the full
 *     [SCHENGEN_THRESHOLD_DAYS] days without exceeding 90/180. Requires zero
 *     Schengen presence in the preceding 90 days.
 *
 * The walk is capped at one year forward; if no eligible date is found within
 * that horizon the cap day is returned so callers always get a usable answer.
 */
data class SchengenReentry(
    val earliestReentry: LocalDate,
    val fullAllowance: LocalDate,
)

fun nextSafeSchengenEntry(
    stays: List<CountryStay>,
    referenceDate: LocalDate,
    now: Instant = Clock.System.now(),
    schengenCountries: Set<String> = SCHENGEN_COUNTRIES,
): SchengenReentry {
    val maxLookAhead = 365
    val capDate = referenceDate.plus(maxLookAhead, DateTimeUnit.DAY)

    // Only days inside [referenceDate - 179, capDate] can ever fall into a queried
    // backward window; materializing every Schengen day EVER made this scale with
    // lifetime presence (years of days × ~700 window scans per emission).
    val horizonStart = referenceDate.minus(SCHENGEN_WINDOW_DAYS - 1, DateTimeUnit.DAY)
    val schengenDays: Set<LocalDate> = buildSet {
        for (stay in stays) {
            if (stay.countryCode !in schengenCountries) continue
            val zone = stay.attributionZone()
            val entryDate = stay.entryAt.toLocalDateTime(zone).date
            val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
            var d = maxOf(entryDate, horizonStart)
            val end = minOf(exitDate, capDate)
            while (d <= end) {
                add(d)
                d = d.plus(1, DateTimeUnit.DAY)
            }
        }
    }

    fun daysInBackwardWindow(at: LocalDate, span: Int): Int {
        val from = at.minus(span, DateTimeUnit.DAY)
        val to = at.minus(1, DateTimeUnit.DAY)
        return schengenDays.count { it in from..to }
    }

    // The 180-day window ending on entry day E is [E-179, E]; E itself counts as
    // one presence day, so PRIOR presence may occupy [E-179, E-1] — a 179-day
    // backward span, not 180 (checking 180 was off by one day, review §1.5).
    var earliest = referenceDate
    while (earliest <= capDate && daysInBackwardWindow(earliest, SCHENGEN_WINDOW_DAYS - 1) > SCHENGEN_THRESHOLD_DAYS - 1) {
        earliest = earliest.plus(1, DateTimeUnit.DAY)
    }

    var full = referenceDate
    while (full <= capDate && daysInBackwardWindow(full, SCHENGEN_THRESHOLD_DAYS) > 0) {
        full = full.plus(1, DateTimeUnit.DAY)
    }

    return SchengenReentry(earliestReentry = earliest, fullAllowance = full)
}
