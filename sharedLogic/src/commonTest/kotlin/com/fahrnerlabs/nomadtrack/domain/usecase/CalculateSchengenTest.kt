package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalculateSchengenTest {

    private val tz = TimeZone.UTC
    private val refDate = LocalDate(2026, 6, 15)
    private val refNow = LocalDate(2026, 6, 15).atStartOfDayIn(tz)

    @Test
    fun emptyStaysReturnsZero() {
        assertEquals(0, run(stays = emptyList()))
    }

    @Test
    fun staySchengenAndInsideWindowCounts() {
        assertEquals(10, run(stays = listOf(stay("DE", "2026-04-01", "2026-04-10"))))
    }

    @Test
    fun nonSchengenCountryIsExcluded() {
        // GB is not Schengen
        assertEquals(0, run(stays = listOf(stay("GB", "2026-04-01", "2026-04-10"))))
    }

    @Test
    fun stayEntirelyBeforeWindowIsExcluded() {
        // Window starts 2025-12-18 (180 days ending 2026-06-15)
        assertEquals(0, run(stays = listOf(stay("DE", "2025-01-01", "2025-03-01"))))
    }

    @Test
    fun stayIsClippedAtWindowStart() {
        // 2025-12-15..2025-12-25 clipped to 2025-12-18..2025-12-25 = 8 days
        assertEquals(8, run(stays = listOf(stay("DE", "2025-12-15", "2025-12-25"))))
    }

    @Test
    fun openStayUsesNowAsEffectiveExit() {
        // 2026-06-01..2026-06-15 (now) = 15 days
        assertEquals(15, run(stays = listOf(stay("DE", "2026-06-01", null))))
    }

    @Test
    fun adjacentSchengenStaysShareBoundaryDayAsOne() {
        val de = stay("DE", "2026-03-10", "2026-03-15")
        val fr = stay("FR", "2026-03-15", "2026-03-20")
        // Union: Mar 10..Mar 20 = 11 days, NOT 12
        assertEquals(11, run(stays = listOf(de, fr)))
    }

    @Test
    fun mixOfSchengenAndNonSchengenOnlyCountsSchengen() {
        val de = stay("DE", "2026-04-01", "2026-04-10")
        val gb = stay("GB", "2026-04-10", "2026-04-15")
        assertEquals(10, run(stays = listOf(de, gb)))
    }

    @Test
    fun monacoIsCountedAsSchengen() {
        assertEquals(5, run(stays = listOf(stay("MC", "2026-05-01", "2026-05-05"))))
    }

    @Test
    fun windowSizeIsExactly180Days() {
        // Stay that covers the entire 180-day window
        val stay = stay("DE", "2025-01-01", null)
        assertEquals(SCHENGEN_WINDOW_DAYS, run(stays = listOf(stay)))
    }

    @Test
    fun overlappingStaysInSameCountryDoNotDoubleCount() {
        // Two stays in DE that share days — set semantics keeps each day once
        val a = stay("DE", "2026-04-01", "2026-04-10")
        val b = stay("DE", "2026-04-05", "2026-04-15")
        // Union 2026-04-01..2026-04-15 = 15 days
        assertEquals(15, run(stays = listOf(a, b)))
    }

    @Test
    fun nextSafeEntryWithNoSchengenHistoryIsToday() {
        val result = nextSafeSchengenEntry(
            stays = emptyList(),
            referenceDate = refDate,
            timeZone = tz,
            now = refNow,
        )
        assertEquals(refDate, result.earliestReentry)
        assertEquals(refDate, result.fullAllowance)
    }

    @Test
    fun nextSafeEntryAfterContinuous90DayMaxedStay() {
        // User just exited Schengen yesterday after maxing out 90 days (Mar 17 → Jun 14
        // inclusive = 90 days). Today (Jun 15) the trailing window has 90 days, so
        // re-entry needs at least one day to roll out.
        val maxed = stay("DE", "2026-03-17", "2026-06-14")
        val result = nextSafeSchengenEntry(
            stays = listOf(maxed),
            referenceDate = refDate,
            timeZone = tz,
            now = refNow,
        )
        // Earliest 1-day re-entry day E: the 180-day window ending on E is
        // [E-179, E] and E itself counts as one day, so prior presence in
        // [E-179, E-1] must be ≤ 89 → Mar 17 must fall before E-179 →
        // E > Sep 12 → Sep 13. (Check: window [Mar 18, Sep 12] holds 89 prior
        // days + entry day = exactly 90.)
        assertEquals(LocalDate(2026, 9, 13), result.earliestReentry)
        // Full 90-day allowance: D-90 must be > Jun 14 (last Schengen day) → D ≥ Sep 13.
        assertEquals(LocalDate(2026, 9, 13), result.fullAllowance)
    }

    @Test
    fun earliestReentryIsNeverLaterThanFullAllowance() {
        // A 1-day visit is a strictly weaker ask than a full 90-day stay, so
        // earliestReentry ≤ fullAllowance must hold for any history. The maxed
        // 90-day stay is exactly the case where the pre-fix off-by-one
        // (review §1.5) inverted the two.
        val maxed = stay("DE", "2026-03-17", "2026-06-14")
        val result = nextSafeSchengenEntry(
            stays = listOf(maxed),
            referenceDate = refDate,
            timeZone = tz,
            now = refNow,
        )
        assertTrue(
            result.earliestReentry <= result.fullAllowance,
            "earliestReentry ${result.earliestReentry} must not be later than " +
                "fullAllowance ${result.fullAllowance}",
        )
    }

    @Test
    fun nextSafeEntryWhenStaysAreOutsideWindowReturnsToday() {
        // A stay older than 180 days from refDate has no bearing on next re-entry.
        val old = stay("DE", "2024-01-01", "2024-03-01")
        val result = nextSafeSchengenEntry(
            stays = listOf(old),
            referenceDate = refDate,
            timeZone = tz,
            now = refNow,
        )
        assertEquals(refDate, result.earliestReentry)
        assertEquals(refDate, result.fullAllowance)
    }

    @Test
    fun nextSafeEntryWithThirtyRecentDaysAllowsImmediateButNotFull() {
        // 30 days in Schengen ending yesterday → today the 180-d window has 30 days
        // of presence, well under 90. So earliest = today. But full 90-day allowance
        // requires zero presence in past 90 days → 90 days after the last presence
        // day (May 14) → Aug 12.
        val recent = stay("DE", "2026-04-15", "2026-05-14")
        val result = nextSafeSchengenEntry(
            stays = listOf(recent),
            referenceDate = refDate,
            timeZone = tz,
            now = refNow,
        )
        assertEquals(refDate, result.earliestReentry)
        // D-90 must be > May 14 (last Schengen day) → D ≥ Aug 13.
        assertEquals(LocalDate(2026, 8, 13), result.fullAllowance)
    }

    private fun run(stays: List<CountryStay>): Int = calculateSchengenDays(
        stays = stays,
        referenceDate = refDate,
        timeZone = tz,
        now = refNow,
    )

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
    )

}
