package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.ceil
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

/**
 * The tax year containing [referenceDate], where the tax year starts on day 1 of
 * [startMonth] (1..12). For [startMonth] == 1 this is just the calendar year of
 * [referenceDate]. For [startMonth] == 4 (UK / India / HK) and a reference date in
 * March, this returns Apr 1 of the previous year through Mar 31 of the reference
 * year.
 */
fun taxYearWindow(referenceDate: LocalDate, startMonth: Int): ClosedRange<LocalDate> {
    require(startMonth in 1..12) { "startMonth must be 1..12, was $startMonth" }
    val startYear = if (referenceDate.monthNumber >= startMonth) {
        referenceDate.year
    } else {
        referenceDate.year - 1
    }
    val start = LocalDate(startYear, startMonth, 1)
    val end = LocalDate(startYear + 1, startMonth, 1).minus(1, DateTimeUnit.DAY)
    return start..end
}

/**
 * Human-readable label for the tax year, e.g. "2026" when [startMonth] is January
 * or "tax year 2025/26" when it spans two calendar years.
 */
fun taxYearLabel(window: ClosedRange<LocalDate>, startMonth: Int): String {
    if (startMonth == 1) return window.start.year.toString()
    val startYear = window.start.year
    val endYearShort = ((startYear + 1) % 100).toString().padStart(2, '0')
    return "tax year $startYear/$endYearShort"
}

/**
 * Linear forward projection of when [countryCode] will hit [threshold] days inside
 * [taxYearWindow], assuming the user keeps the same cadence they've had over the
 * last [cadenceWindowDays] days.
 *
 * Returns null when the projection isn't meaningful:
 *   - cadence is zero (no presence in the last [cadenceWindowDays]),
 *   - the user is already at or over the threshold,
 *   - the projected date falls outside [taxYearWindow] (won't hit this year).
 *
 * Naive but transparent — the cadence calc is just "days in country / window days",
 * easy to explain to a tax auditor and obvious when its assumptions break down.
 */
fun projectResidencyThreshold(
    stays: List<CountryStay>,
    countryCode: String,
    today: LocalDate,
    taxYearWindow: ClosedRange<LocalDate>,
    threshold: Int = RESIDENCY_THRESHOLD_DAYS,
    cadenceWindowDays: Int = 90,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    now: Instant = Clock.System.now(),
): LocalDate? {
    require(cadenceWindowDays > 0) { "cadenceWindowDays must be > 0" }

    val daysInYear = calculateDaysInCountries(stays, taxYearWindow, timeZone, now)[countryCode] ?: 0
    if (daysInYear >= threshold) return null

    val cadenceStart = today.minus(cadenceWindowDays - 1, DateTimeUnit.DAY)
    val recentDays = calculateDaysInCountries(stays, cadenceStart..today, timeZone, now)[countryCode] ?: 0
    if (recentDays == 0) return null

    val cadence = recentDays.toDouble() / cadenceWindowDays
    val daysNeeded = ceil((threshold - daysInYear).toDouble() / cadence).toInt()
    val projected = today.plus(daysNeeded, DateTimeUnit.DAY)
    if (projected > taxYearWindow.endInclusive) return null
    return projected
}
