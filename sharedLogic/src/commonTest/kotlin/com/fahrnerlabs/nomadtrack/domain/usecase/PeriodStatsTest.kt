package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodStatsTest {

    private val tz = TimeZone.UTC
    private val now = LocalDate.parse("2026-06-15").atStartOfDayIn(tz)

    @Test
    fun `matches the individual calculators it wraps`() {
        val stays = listOf(
            stay("DE", "2026-03-01", "2026-04-15"),
            stay("TH", "2026-04-20", "2026-06-01"),
        )
        val stats = computePeriodStats(stays, taxYearStartMonth = 1, now = now, todayZone = tz)

        assertEquals(LocalDate(2026, 6, 15), stats.today)
        assertEquals(LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31), stats.window)
        assertEquals(StatsPeriod.CalendarYear(2026), stats.period)
        // periodLabel stays for the CSV/PDF export paths.
        assertEquals("2026", stats.periodLabel)
        assertEquals(calculateDaysInCountries(stays, stats.window, now), stats.daysByCountry)
        assertEquals(calculateSchengenDays(stays, stats.today, now), stats.schengenDays)
        assertEquals(nextSafeSchengenEntry(stays, stats.today, now), stats.schengenReentry)
    }

    @Test
    fun `april tax year picks the window containing today`() {
        val stats = computePeriodStats(emptyList(), taxYearStartMonth = 4, now = now, todayZone = tz)
        assertEquals(LocalDate(2026, 4, 1)..LocalDate(2027, 3, 31), stats.window)
        assertEquals(StatsPeriod.TaxYear(startYear = 2026, endYearTwoDigit = "27"), stats.period)
        assertEquals("tax year 2026/27", stats.periodLabel)
    }

    private fun stay(country: String, entry: String, exit: String?): CountryStay = CountryStay(
        id = 0,
        countryCode = country,
        entryAt = LocalDate.parse(entry).atStartOfDayIn(tz),
        exitAt = exit?.let { LocalDate.parse(it).atStartOfDayIn(tz) },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        tz = "UTC",
    )
}
