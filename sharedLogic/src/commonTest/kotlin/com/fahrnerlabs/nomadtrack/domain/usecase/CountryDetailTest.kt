package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class CountryDetailTest {

    private val zone = TimeZone.UTC
    private val today = LocalDate(2026, 10, 15)
    private val now = Instant.parse("2026-10-15T12:00:00Z")
    private val window = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31)

    @Test
    fun `chart series counts only this country's days cumulatively across the tax year`() {
        val stays = listOf(
            stay(1, "DE", "2026-03-01", "2026-03-03"), // 3 days
            stay(2, "FR", "2026-03-04", "2026-03-10"), // other country
            stay(3, "DE", "2026-10-01", null), // open, clipped at today: 15 days
        )

        val series = countryCumulativeHistory(stays, "DE", window, today, now)

        assertEquals(LocalDate(2026, 1, 1), series.first().first)
        assertEquals(today, series.last().first)
        assertEquals(0, series.first().second)
        assertEquals(0, series.first { it.first == LocalDate(2026, 2, 28) }.second)
        assertEquals(1, series.first { it.first == LocalDate(2026, 3, 1) }.second)
        assertEquals(3, series.first { it.first == LocalDate(2026, 3, 3) }.second)
        assertEquals(3, series.first { it.first == LocalDate(2026, 3, 4) }.second)
        assertEquals(18, series.last().second)
        assertEquals((LocalDate(2026, 1, 1).toEpochDays()..today.toEpochDays()).count(), series.size)
    }

    @Test
    fun `chart series counts overlapping same-country stays once and clips to the window`() {
        val stays = listOf(
            stay(1, "DE", "2025-12-20", "2026-01-02"), // 2 days inside window
            stay(2, "DE", "2026-01-02", "2026-01-05"), // overlapping boundary day once: +3
        )

        val series = countryCumulativeHistory(stays, "DE", window, today, now)

        assertEquals(2, series.first { it.first == LocalDate(2026, 1, 2) }.second)
        assertEquals(5, series.first { it.first == LocalDate(2026, 1, 5) }.second)
    }

    @Test
    fun `country charts appear from 14 recorded days and not before`() {
        assertFalse(countryDetailChartsAvailable(0))
        assertFalse(countryDetailChartsAvailable(13))
        assertTrue(countryDetailChartsAvailable(14))
        assertTrue(countryDetailChartsAvailable(106))
    }

    @Test
    fun `183-day country limit follows the tax threshold and caps at Warning`() {
        assertEquals(StatusLevel.NORMAL, countryDetailLimitStatus(145))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(146))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(182))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(183))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(200))
    }

    @Test
    fun `183-day country limit honours a custom warning lead`() {
        val thresholds = StatusThresholds(taxWarningDays = 20)
        assertEquals(StatusLevel.NORMAL, countryDetailLimitStatus(161, thresholds))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(162, thresholds))
        assertEquals(StatusLevel.WARNING, countryDetailLimitStatus(183, thresholds))
    }

    @Test
    fun `edited stay reports the old exit value struck next to the new one`() {
        val edited = stay(
            id = 1,
            country = "DE",
            entry = "2026-09-14",
            exit = "2026-09-28",
            source = StaySource.EDITED,
            previousEntry = "2026-09-14",
            previousExit = "2026-09-27",
        )

        assertEquals(
            listOf(
                StayDateChange(
                    field = StayDateField.EXIT,
                    current = LocalDate(2026, 9, 28),
                    previous = LocalDate(2026, 9, 27),
                ),
            ),
            stayDateChanges(edited, zone),
        )
    }

    @Test
    fun `edited stay reports entry and exit changes in order`() {
        val edited = stay(
            id = 1,
            country = "DE",
            entry = "2026-09-15",
            exit = "2026-09-28",
            source = StaySource.EDITED,
            previousEntry = "2026-09-14",
            previousExit = "2026-09-27",
        )

        assertEquals(
            listOf(
                StayDateChange(StayDateField.ENTRY, LocalDate(2026, 9, 15), LocalDate(2026, 9, 14)),
                StayDateChange(StayDateField.EXIT, LocalDate(2026, 9, 28), LocalDate(2026, 9, 27)),
            ),
            stayDateChanges(edited, zone),
        )
    }

    @Test
    fun `stay without a differing previous value has no change line`() {
        val unchanged = stay(
            id = 1,
            country = "DE",
            entry = "2026-09-14",
            exit = "2026-09-28",
            source = StaySource.EDITED,
            previousEntry = "2026-09-14",
            previousExit = "2026-09-28",
        )
        val manual = stay(2, "DE", "2026-09-14", "2026-09-28")

        assertTrue(stayDateChanges(unchanged, zone).isEmpty())
        assertTrue(stayDateChanges(manual, zone).isEmpty())
    }

    private fun stay(
        id: Long,
        country: String,
        entry: String,
        exit: String?,
        source: StaySource = StaySource.AUTO,
        previousEntry: String? = null,
        previousExit: String? = null,
    ): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = Instant.parse("${entry}T12:00:00Z"),
        exitAt = exit?.let { Instant.parse("${it}T12:00:00Z") },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        source = source,
        previousEntryAt = previousEntry?.let { Instant.parse("${it}T12:00:00Z") },
        previousExitAt = previousExit?.let { Instant.parse("${it}T12:00:00Z") },
    )
}
