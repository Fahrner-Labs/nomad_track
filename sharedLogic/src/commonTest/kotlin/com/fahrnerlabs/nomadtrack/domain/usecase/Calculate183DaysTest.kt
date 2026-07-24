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
    fun sameCountryAdjacentStaysCountBoundaryDayOnce() {
        // The exact shape splitStay produces: first half exits on the day the
        // second half enters. That day is one physical-presence day, not two —
        // splitting a stay must never change the country's day count (§1.3).
        val firstHalf = stay(country = "DE", entry = "2026-03-01", exit = "2026-03-10")
        val secondHalf = stay(country = "DE", entry = "2026-03-10", exit = "2026-03-20")
        val result = calculateDaysInCountries(
            stays = listOf(firstHalf, secondHalf),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        assertEquals(20, result["DE"])
    }

    @Test
    fun sameCountryOverlappingStaysCountEachDayOnce() {
        val a = stay(country = "DE", entry = "2026-04-01", exit = "2026-04-10")
        val b = stay(country = "DE", entry = "2026-04-05", exit = "2026-04-15")
        val result = calculateDaysInCountries(
            stays = listOf(a, b),
            window = year2026,
            timeZone = tz,
            now = instant("2026-06-15"),
        )
        // Union 2026-04-01..2026-04-15 = 15 days
        assertEquals(15, result["DE"])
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

    @Test
    fun projectionNoDataWhenNoRecentPresenceAndNoOpenStay() {
        // Stays in DE last year, none in the cadence window → NoData.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2025-01-01", "2025-12-31")),
            countryCode = "DE",
            today = LocalDate(2026, 6, 1),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 6, 1).atStartOfDayIn(tz),
        )
        assertEquals(ResidencyProjection.NoData, result)
    }

    @Test
    fun projectionAlreadyOverWhenPastThreshold() {
        // 200 days in DE this tax year — already over 183.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2026-01-01", "2026-07-19")),
            countryCode = "DE",
            today = LocalDate(2026, 7, 19),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 7, 19).atStartOfDayIn(tz),
        )
        assertEquals(ResidencyProjection.AlreadyOver, result)
    }

    @Test
    fun projectionOpenStayUsesUnitCadence() {
        // Even though the previous 90 days only contain ~47 country days, the open
        // stay forces cadence to 1.0 — projection = today + (183 - currentDays).
        // Days-in-year as of Jun 1 = 152 (Jan 1..Jun 1 = 152 in a non-leap year).
        // Remaining = 31 → projected = Jul 2.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2026-01-01", null)),
            countryCode = "DE",
            today = LocalDate(2026, 6, 1),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 6, 1).atStartOfDayIn(tz),
        )
        assertEquals(
            ResidencyProjection.CrossesIn(LocalDate(2026, 7, 2)),
            result,
        )
    }

    @Test
    fun projectionFreshlyArrivedOpenStayHitsThresholdLater() {
        // Open stay started 30 days ago. Without the open-stay rule, last-90-day
        // cadence would be 30/90 = 0.33 and the projection would land past year
        // end. With cadence forced to 1.0, projection = today + (183 - 30) days.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("VN", "2026-04-30", null)),
            countryCode = "VN",
            today = LocalDate(2026, 5, 29),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 5, 29).atStartOfDayIn(tz),
        )
        assertEquals(
            ResidencyProjection.CrossesIn(LocalDate(2026, 10, 29)),
            result,
        )
    }

    @Test
    fun projectionNeverThisYearWhenCadenceTooLow() {
        // 45-day stay sitting inside the cadence window (Feb 1 .. May 1):
        // cadence = 45 / 90 = 0.5. Days-in-year as of May 1 = 45.
        // Remaining 138 / 0.5 = 276 days → projection May 1 + 276 = Feb 1 2027.
        // Past calendar-year end → NeverThisYear.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2026-02-15", "2026-03-31")),
            countryCode = "DE",
            today = LocalDate(2026, 5, 1),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 5, 1).atStartOfDayIn(tz),
        )
        assertEquals(ResidencyProjection.NeverThisYear, result)
    }

    @Test
    fun projectionSimplifiedForcesUnitCadenceEvenWithoutRecentPresence() {
        // No presence in cadence window AND no open stay → would normally be NoData.
        // Simplified mode forces cadence to 1.0. Days-in-year as of May 1 = 30
        // (Jan 1-30 only). Remaining 153 → projection May 1 + 153 = Oct 1.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2026-01-01", "2026-01-30")),
            countryCode = "DE",
            today = LocalDate(2026, 5, 1),
            taxYearWindow = window,
            timeZone = tz,
            now = LocalDate(2026, 5, 1).atStartOfDayIn(tz),
            simplified = true,
        )
        assertEquals(
            ResidencyProjection.CrossesIn(LocalDate(2026, 10, 1)),
            result,
        )
    }

    @Test
    fun projectionRespectsCustomThreshold() {
        // Threshold = 60. Open stay since Jan 1, today Jan 15 → cadence forced to 1.0
        // by open stay rule. Remaining 60 - 15 = 45 days → Mar 1.
        val window = calendarYearWindow(2026)
        val result = projectResidencyThreshold(
            stays = listOf(stay("DE", "2026-01-01", null)),
            countryCode = "DE",
            today = LocalDate(2026, 1, 15),
            taxYearWindow = window,
            threshold = 60,
            timeZone = tz,
            now = LocalDate(2026, 1, 15).atStartOfDayIn(tz),
        )
        assertEquals(
            ResidencyProjection.CrossesIn(LocalDate(2026, 3, 1)),
            result,
        )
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
