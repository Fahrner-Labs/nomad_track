package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.attributionZone
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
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
 * exit for open stays), then counts unique inclusive local calendar days per country code.
 * Days are bucketed in each stay's ATTRIBUTION zone (capture zone for auto-detected stays,
 * the country's representative zone otherwise — see CountryTimeZones), so the same history
 * yields the same counts no matter where the report is generated (§1.10). Both endpoints
 * count — a same-day cross-border move adds one day to *each* country, matching how every
 * "183-day" rule we care about scores physical-presence days. Within one country, however,
 * each calendar day counts at most once: adjacent stays that share a boundary day (e.g.
 * produced by splitStay) and overlapping stays must not inflate the count.
 */
fun calculateDaysInCountries(
    stays: List<CountryStay>,
    window: ClosedRange<LocalDate>,
    now: Instant = Clock.System.now(),
): Map<String, Int> {
    val daysByCountry = mutableMapOf<String, MutableSet<LocalDate>>()
    for (stay in stays) {
        val zone = stay.attributionZone()
        val entryDate = stay.entryAt.toLocalDateTime(zone).date
        val exitDate = (stay.exitAt ?: now).toLocalDateTime(zone).date
        val start = maxOf(entryDate, window.start)
        val end = minOf(exitDate, window.endInclusive)
        if (start > end) continue
        val days = daysByCountry.getOrPut(stay.countryCode) { mutableSetOf() }
        var date = start
        while (date <= end) {
            days.add(date)
            date = date.plus(1, DateTimeUnit.DAY)
        }
    }
    return daysByCountry.mapValues { (_, days) -> days.size }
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
 * Structured counterpart of [taxYearLabel]: carries the period as data so UI
 * layers can localise the label at composition time instead of receiving a
 * pre-built English string. [taxYearLabel] stays alive for the CSV/PDF export
 * paths, which render device-locale-independent English reports.
 */
sealed interface StatsPeriod {
    /** Tax year == calendar year (start month January), rendered as "2026". */
    data class CalendarYear(val year: Int) : StatsPeriod

    /**
     * Tax year spanning two calendar years, rendered as "tax year 2026/27".
     * [endYearTwoDigit] preserves the zero-padded two-digit formatting
     * ("2099/00") that [taxYearLabel] produces.
     */
    data class TaxYear(val startYear: Int, val endYearTwoDigit: String) : StatsPeriod

    /** No window at all — the Map screen's "all time" view. */
    data object AllTime : StatsPeriod
}

/** Same semantics as [taxYearLabel], as data instead of a display string. */
fun taxYearPeriod(window: ClosedRange<LocalDate>, startMonth: Int): StatsPeriod {
    if (startMonth == 1) return StatsPeriod.CalendarYear(window.start.year)
    val startYear = window.start.year
    val endYearShort = ((startYear + 1) % 100).toString().padStart(2, '0')
    return StatsPeriod.TaxYear(startYear, endYearShort)
}

/**
 * Outcome of [projectResidencyThreshold]. Communicates not just "when" but "why" —
 * a card showing the result can render a useful sublabel for every case rather
 * than going silent when the projection isn't a specific date.
 */
sealed interface ResidencyProjection {
    /** Linear extrapolation lands on this date inside the tax year. */
    data class CrossesIn(val date: LocalDate) : ResidencyProjection

    /** Cadence-based projection lands past the tax year end — staying at the
     *  current rate, the user won't cross the threshold this period. */
    data object NeverThisYear : ResidencyProjection

    /** User is already at or over the threshold for this country in this period. */
    data object AlreadyOver : ResidencyProjection

    /** No basis for a projection — no presence in the cadence window AND no open
     *  stay in this country. */
    data object NoData : ResidencyProjection
}

/**
 * Linear forward projection of when [countryCode] will hit [threshold] days
 * inside [taxYearWindow], assuming the user keeps the same cadence.
 *
 * Cadence model:
 *   - When the user has an OPEN stay in [countryCode] (they're "here right now"),
 *     cadence is fixed at 1.0 — every future day adds to the count. This is the
 *     correct answer for "if I stay, when do I hit 183?"
 *   - Otherwise, cadence = days-in-country over the last [cadenceWindowDays] days,
 *     divided by [cadenceWindowDays]. Naive but transparent and easy to explain.
 */
fun projectResidencyThreshold(
    stays: List<CountryStay>,
    countryCode: String,
    today: LocalDate,
    taxYearWindow: ClosedRange<LocalDate>,
    threshold: Int = RESIDENCY_THRESHOLD_DAYS,
    cadenceWindowDays: Int = 90,
    now: Instant = Clock.System.now(),
    simplified: Boolean = false,
): ResidencyProjection {
    require(cadenceWindowDays > 0) { "cadenceWindowDays must be > 0" }

    val daysInYear = calculateDaysInCountries(stays, taxYearWindow, now)[countryCode] ?: 0
    if (daysInYear >= threshold) return ResidencyProjection.AlreadyOver

    val hasOpenStayHere = stays.any { it.exitAt == null && it.countryCode == countryCode }
    val cadence: Double = when {
        simplified -> 1.0
        hasOpenStayHere -> 1.0
        else -> {
            val cadenceStart = today.minus(cadenceWindowDays - 1, DateTimeUnit.DAY)
            val recentDays = calculateDaysInCountries(
                stays = stays,
                window = cadenceStart..today,
                now = now,
            )[countryCode] ?: 0
            if (recentDays == 0) return ResidencyProjection.NoData
            recentDays.toDouble() / cadenceWindowDays
        }
    }

    val daysNeeded = ceil((threshold - daysInYear).toDouble() / cadence).toInt()
    val projected = today.plus(daysNeeded, DateTimeUnit.DAY)
    return if (projected > taxYearWindow.endInclusive) {
        ResidencyProjection.NeverThisYear
    } else {
        ResidencyProjection.CrossesIn(projected)
    }
}
