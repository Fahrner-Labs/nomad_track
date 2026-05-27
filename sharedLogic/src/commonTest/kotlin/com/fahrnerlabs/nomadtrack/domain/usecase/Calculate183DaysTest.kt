package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class Calculate183DaysTest {

    private val tz = TimeZone.UTC
    private val year2026 = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31)

    @Test
    fun emptyStaysReturnsEmptyMap() {
        val result = calculateDaysInCountries(
            stays = emptyList(),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun closedStayFullyInsideWindowCountsInclusiveDays() {
        val stay = stay(country = "DE", entry = "2026-03-01", exit = "2026-03-15")
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertEquals(15, result["DE"])
    }

    @Test
    fun openStayUsesNowAsEffectiveExit() {
        val stay = stay(country = "DE", entry = "2026-06-01", exit = null)
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertEquals(15, result["DE"])
    }

    @Test
    fun stayClippedAtWindowStart() {
        val stay = stay(country = "DE", entry = "2025-12-15", exit = "2026-01-10")
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertEquals(10, result["DE"])
    }

    @Test
    fun stayClippedAtWindowEnd() {
        val stay = stay(country = "DE", entry = "2026-12-20", exit = "2027-01-15")
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2027-02-01"),
        )
        assertEquals(12, result["DE"])
    }

    @Test
    fun stayEntirelyBeforeWindowIsExcluded() {
        val stay = stay(country = "DE", entry = "2025-01-01", exit = "2025-06-01")
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun stayEntirelyAfterWindowIsExcluded() {
        val stay = stay(country = "DE", entry = "2027-03-01", exit = "2027-04-01")
        val result = calculateDaysInCountries(
            stays = listOf(stay),
            window = year2026,
            timeZone = tz,
            now = instant("2027-05-01"),
        )
        assertNull(result["DE"])
    }

    @Test
    fun adjacentStaysDoubleCountTheBoundaryDay() {
        val de = stay(country = "DE", entry = "2026-03-10", exit = "2026-03-15")
        val fr = stay(country = "FR", entry = "2026-03-15", exit = "2026-03-20")
        val result = calculateDaysInCountries(
            stays = listOf(de, fr),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertEquals(6, result["DE"])
        assertEquals(6, result["FR"])
    }

    @Test
    fun multipleStaysInSameCountrySumDays() {
        val first = stay(country = "DE", entry = "2026-01-01", exit = "2026-01-10")
        val second = stay(country = "DE", entry = "2026-06-01", exit = "2026-06-15")
        val result = calculateDaysInCountries(
            stays = listOf(first, second),
            window = year2026,
            timeZone = tz,
            now = instant("2026-12-01"),
        )
        assertEquals(25, result["DE"])
    }

    @Test
    fun multiCountryWindowReturnsPerCountryCounts() {
        val de = stay(country = "DE", entry = "2026-01-01", exit = "2026-02-01")
        val fr = stay(country = "FR", entry = "2026-02-01", exit = "2026-03-01")
        val it = stay(country = "IT", entry = "2026-03-01", exit = null)
        val result = calculateDaysInCountries(
            stays = listOf(de, fr, it),
            window = year2026,
            timeZone = tz,
            now = instant("2026-04-15"),
        )
        assertEquals(32, result["DE"])
        assertEquals(29, result["FR"])
        assertEquals(46, result["IT"])
    }

    @Test
    fun calendarYearWindowSpansJanuaryToDecember() {
        val window = calendarYearWindow(2026)
        assertEquals(LocalDate(2026, 1, 1), window.start)
        assertEquals(LocalDate(2026, 12, 31), window.endInclusive)
    }

    @Test
    fun taxYearWindowJanStartMatchesCalendarYear() {
        val window = taxYearWindow(LocalDate(2026, 5, 15), startMonth = 1)
        assertEquals(LocalDate(2026, 1, 1), window.start)
        assertEquals(LocalDate(2026, 12, 31), window.endInclusive)
        assertEquals("2026", taxYearLabel(window, startMonth = 1))
    }

    @Test
    fun taxYearWindowAprilStartReferenceInMayReturnsCurrentYearWindow() {
        // UK: tax year April N to March N+1. May 2026 falls in 2026/27.
        val window = taxYearWindow(LocalDate(2026, 5, 15), startMonth = 4)
        assertEquals(LocalDate(2026, 4, 1), window.start)
        assertEquals(LocalDate(2027, 3, 31), window.endInclusive)
        assertEquals("tax year 2026/27", taxYearLabel(window, startMonth = 4))
    }

    @Test
    fun taxYearWindowAprilStartReferenceInFebReturnsPreviousYearWindow() {
        // February 2026 falls in 2025/26 (started April 2025).
        val window = taxYearWindow(LocalDate(2026, 2, 15), startMonth = 4)
        assertEquals(LocalDate(2025, 4, 1), window.start)
        assertEquals(LocalDate(2026, 3, 31), window.endInclusive)
        assertEquals("tax year 2025/26", taxYearLabel(window, startMonth = 4))
    }

    @Test
    fun taxYearWindowJulStartHandlesAustraliaBoundary() {
        // Australia: tax year July N to June N+1. June 30 2026 is the last day of 2025/26.
        val window = taxYearWindow(LocalDate(2026, 6, 30), startMonth = 7)
        assertEquals(LocalDate(2025, 7, 1), window.start)
        assertEquals(LocalDate(2026, 6, 30), window.endInclusive)
    }

    @Test
    fun taxYearWindowReferenceOnStartDayBelongsToNewYear() {
        // On Apr 1 itself the user has rolled into the next tax year.
        val window = taxYearWindow(LocalDate(2026, 4, 1), startMonth = 4)
        assertEquals(LocalDate(2026, 4, 1), window.start)
        assertEquals(LocalDate(2027, 3, 31), window.endInclusive)
    }

    private fun instant(yyyymmdd: String): Instant =
        LocalDate.parse(yyyymmdd).atStartOfDayIn(tz)

    private fun stay(country: String, entry: String, exit: String?): CountryStay = CountryStay(
        id = 0,
        countryCode = country,
        entryAt = instant(entry),
        exitAt = exit?.let(::instant),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
    )
}
