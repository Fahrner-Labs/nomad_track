package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatsSummaryTest {

    private val utc = TimeZone.UTC
    private val year2026 = LocalDate(2026, 1, 1)..LocalDate(2026, 12, 31)

    @Test
    fun `charts need 14 recorded days`() {
        assertFalse(chartsAvailable(0))
        assertFalse(chartsAvailable(13))
        assertTrue(chartsAvailable(14))
        assertTrue(chartsAvailable(106))
    }

    @Test
    fun `days per month counts unique recorded calendar days across countries`() {
        val stays = listOf(
            stay("DE", "2026-01-30", "2026-02-02"),
            stay("FR", "2026-02-02", "2026-02-03"),
        )

        val months = calculateDaysByMonth(
            stays = stays,
            window = year2026,
            today = LocalDate(2026, 12, 31),
            now = instant("2026-12-31"),
        )

        assertEquals((1..12).toList(), months.map { it.monthNumber })
        assertEquals(listOf(2, 3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0), months.map { it.days })
        assertEquals(5, months.sumOf { it.days })
    }

    @Test
    fun `days per month follows the tax-year window and month order`() {
        val window = LocalDate(2026, 4, 1)..LocalDate(2027, 3, 31)
        val stays = listOf(
            stay("DE", "2026-04-01", "2026-04-02"),
            stay("DE", "2027-01-10", "2027-01-11"),
            stay("DE", "2026-03-30", "2026-03-31"),
            stay("DE", "2027-04-01", "2027-04-02"),
        )

        val months = calculateDaysByMonth(
            stays = stays,
            window = window,
            today = LocalDate(2027, 3, 31),
            now = instant("2027-03-31"),
        )

        assertEquals(listOf(4, 5, 6, 7, 8, 9, 10, 11, 12, 1, 2, 3), months.map { it.monthNumber })
        assertEquals(2, months.first().days)
        assertEquals(2, months[9].days)
        assertEquals(4, months.sumOf { it.days })
    }

    @Test
    fun `days per month uses today for an open stay and drops future days`() {
        val stays = listOf(stay("DE", "2026-02-27", null))

        val months = calculateDaysByMonth(
            stays = stays,
            window = year2026,
            today = LocalDate(2026, 3, 2),
            now = instant("2026-03-02"),
        )

        assertEquals(2, months[1].days)
        assertEquals(2, months[2].days)
    }

    @Test
    fun `average days per month counts only elapsed months`() {
        val stays = listOf(
            stay("DE", "2026-01-01", "2026-01-04"),
            stay("FR", "2026-02-01", "2026-02-04"),
        )

        val months = calculateDaysByMonth(
            stays = stays,
            window = year2026,
            today = LocalDate(2026, 2, 10),
            now = instant("2026-02-10"),
        )

        assertTrue(months[0].isElapsed)
        assertTrue(months[1].isElapsed)
        assertFalse(months[2].isElapsed)
        assertEquals(4, averageDaysByMonth(months))
        assertEquals(0, averageDaysByMonth(emptyList()))
    }

    @Test
    fun `border crossings count recorded crossings in the window and skip the baseline`() {
        val crossings = listOf(
            crossing("2025-12-31", CrossingSource.BASELINE),
            crossing("2026-01-15", CrossingSource.AUTO),
            crossing("2026-06-01", CrossingSource.MANUAL),
            crossing("2026-11-20", CrossingSource.EDITED),
            crossing("2027-01-01", CrossingSource.AUTO),
        )

        assertEquals(
            3,
            countBorderCrossings(crossings, year2026, TimeZone.UTC),
        )
    }

    @Test
    fun `border crossing dates use the supplied time zone`() {
        val instant = Instant.parse("2026-01-01T02:00:00Z")
        val crossings = listOf(
            BorderCrossing(
                id = 1,
                departureAt = instant,
                arrivalAt = instant,
                fromCountryCode = "DE",
                toCountryCode = "FR",
                notes = null,
                source = CrossingSource.AUTO,
                createdAt = instant,
                tz = "America/New_York",
            ),
        )

        assertEquals(0, countBorderCrossings(crossings, year2026, TimeZone.of("America/New_York")))
        assertEquals(1, countBorderCrossings(crossings, year2026, TimeZone.UTC))
    }

    @Test
    fun `longest stay counts inclusive days clipped to the period`() {
        val stays = listOf(
            stay("DE", "2026-03-01", "2026-04-15"),
            stay("FR", "2026-04-20", "2026-06-01"),
        )

        assertEquals(
            46,
            longestStayDays(
                stays = stays,
                window = year2026,
                today = LocalDate(2026, 6, 15),
                now = instant("2026-06-15"),
            ),
        )
    }

    @Test
    fun `longest stay clips at the window start and uses now for an open stay`() {
        val clipped = listOf(
            stay("DE", "2025-12-20", "2026-01-10"),
            stay("FR", "2026-02-01", "2026-02-05"),
        )
        assertEquals(
            10,
            longestStayDays(clipped, year2026, LocalDate(2026, 6, 15), instant("2026-06-15")),
        )

        val open = listOf(stay("TH", "2026-06-10", null))
        assertEquals(
            6,
            longestStayDays(open, year2026, LocalDate(2026, 6, 15), instant("2026-06-15")),
        )
        assertEquals(0, longestStayDays(emptyList(), year2026, LocalDate(2026, 6, 15), instant("2026-06-15")))
    }

    @Test
    fun `warning country selection follows the tax warning threshold and picks the earliest consequence`() {
        assertNull(selectWarningCountry(mapOf("DE" to 145)))
        assertEquals("DE", selectWarningCountry(mapOf("DE" to 146)))

        val thresholds = StatusThresholds(taxWarningDays = 20)
        assertNull(selectWarningCountry(mapOf("DE" to 161), thresholds = thresholds))
        assertEquals("DE", selectWarningCountry(mapOf("DE" to 162), thresholds = thresholds))
    }

    @Test
    fun `warning country selection picks the country closest to the limit and breaks ties by code`() {
        assertEquals(
            "PT",
            selectWarningCountry(mapOf("DE" to 150, "PT" to 160, "ES" to 30)),
        )
        assertEquals(
            "DE",
            selectWarningCountry(mapOf("PT" to 150, "DE" to 150)),
        )
        assertEquals(
            "DE",
            selectWarningCountry(mapOf("DE" to 183, "PT" to 160)),
        )
        assertNull(selectWarningCountry(emptyMap()))
    }

    private fun stay(country: String, entry: String, exit: String?): CountryStay = CountryStay(
        id = 0,
        countryCode = country,
        entryAt = LocalDate.parse(entry).atStartOfDayIn(utc),
        exitAt = exit?.let { LocalDate.parse(it).atStartOfDayIn(utc) },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
        tz = "UTC",
    )

    private fun crossing(day: String, source: CrossingSource): BorderCrossing {
        val at = LocalDate.parse(day).atStartOfDayIn(utc)
        return BorderCrossing(
            id = 0,
            departureAt = at,
            arrivalAt = at,
            fromCountryCode = if (source == CrossingSource.BASELINE) null else "DE",
            toCountryCode = "FR",
            notes = null,
            source = source,
            createdAt = at,
            tz = "UTC",
        )
    }

    private fun instant(day: String): Instant = LocalDate.parse(day).atStartOfDayIn(utc)
}
