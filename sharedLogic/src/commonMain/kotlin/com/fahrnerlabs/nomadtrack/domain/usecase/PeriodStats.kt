package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The per-period stats block — tax-year window and label, per-country day
 * counts, and the Schengen counter + re-entry dates. This exact assembly was
 * duplicated by Overview, Stats, CountryDetail, and the PDF export controller
 * (review §4.4); sharing it guarantees an exported report can never disagree
 * with the numbers on screen.
 *
 * [todayZone] only decides WHICH day counts as "today" (and therefore which
 * tax year is current) — the device's local calendar is deliberately right
 * for that. Day attribution inside the counters uses each stay's own
 * attribution zone (§1.10).
 */
data class PeriodStats(
    val today: LocalDate,
    val window: ClosedRange<LocalDate>,
    /** Structured period for UI layers to localise at composition. */
    val period: StatsPeriod,
    /** English display label — kept for the CSV/PDF export paths. */
    val periodLabel: String,
    val daysByCountry: Map<String, Int>,
    val schengenDays: Int,
    val schengenReentry: SchengenReentry,
)

fun computePeriodStats(
    stays: List<CountryStay>,
    taxYearStartMonth: Int,
    now: Instant = Clock.System.now(),
    todayZone: TimeZone = TimeZone.currentSystemDefault(),
): PeriodStats {
    val today = now.toLocalDateTime(todayZone).date
    val window = taxYearWindow(today, taxYearStartMonth)
    return PeriodStats(
        today = today,
        window = window,
        period = taxYearPeriod(window, taxYearStartMonth),
        periodLabel = taxYearLabel(window, taxYearStartMonth),
        daysByCountry = calculateDaysInCountries(stays, window, now),
        schengenDays = calculateSchengenDays(stays, today, now),
        schengenReentry = nextSafeSchengenEntry(stays, today, now),
    )
}
