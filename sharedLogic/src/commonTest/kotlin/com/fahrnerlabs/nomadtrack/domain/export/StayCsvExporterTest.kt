package com.fahrnerlabs.nomadtrack.domain.export

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class StayCsvExporterTest {

    private val tz = TimeZone.UTC
    private val now: Instant = LocalDate.parse("2026-06-15").atStartOfDayIn(tz)

    @Test
    fun emptyStaysProducesOnlyHeader() {
        val sb = StringBuilder()
        StayCsvExporter.write(emptyList(), sb, tz, now)
        val lines = sb.toString().lines().filter { it.isNotEmpty() }
        assertEquals(1, lines.size)
        assertEquals(StayCsvExporter.HEADER, lines[0])
    }

    @Test
    fun closedStayRendersAllColumns() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 1, country = "DE", entry = "2026-03-01", exit = "2026-03-15")),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        val row = sb.toString().lines()[1].split(',')
        assertEquals("1", row[0])
        assertEquals("DE", row[1])
        assertEquals("Germany", row[2])
        assertEquals("2026-03-01", row[3])
        assertEquals("00:00:00", row[4])
        assertEquals("2026-03-15", row[5])
        assertEquals("00:00:00", row[6])
        assertEquals("15", row[7])
        assertEquals("HIGH", row[8])
    }

    @Test
    fun openStayHasBlankExitColumnsButDurationToNow() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 2, country = "DE", entry = "2026-06-01", exit = null)),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        val row = sb.toString().lines()[1].split(',')
        assertEquals("", row[5])
        assertEquals("", row[6])
        assertEquals("15", row[7])
    }

    @Test
    fun notesWithCommaIsQuoted() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 3, country = "DE", entry = "2026-03-01", exit = "2026-03-15", notes = "Berlin, Munich")),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        assertTrue("\"Berlin, Munich\"" in sb.toString())
    }

    @Test
    fun notesWithQuoteIsEscapedAndQuoted() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 4, country = "DE", entry = "2026-03-01", exit = "2026-03-15", notes = "Said \"hi\"")),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        assertTrue("\"Said \"\"hi\"\"\"" in sb.toString())
    }

    @Test
    fun notesWithNewlineIsQuoted() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 5, country = "DE", entry = "2026-03-01", exit = "2026-03-15", notes = "Line 1\nLine 2")),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        val text = sb.toString()
        assertTrue("\"Line 1\nLine 2\"" in text)
    }

    @Test
    fun multipleStaysAppearInOrderWithHeaderFirst() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(
                stay(id = 1, country = "DE", entry = "2026-03-01", exit = "2026-03-15"),
                stay(id = 2, country = "FR", entry = "2026-03-15", exit = "2026-04-01"),
            ),
            output = sb,
            timeZone = tz,
            nowForOpenStays = now,
        )
        val lines = sb.toString().lines().filter { it.isNotEmpty() }
        assertEquals(3, lines.size)
        assertTrue(lines[1].startsWith("1,DE,"))
        assertTrue(lines[2].startsWith("2,FR,"))
    }

    private fun stay(
        id: Long,
        country: String,
        entry: String,
        exit: String?,
        notes: String? = null,
    ): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = LocalDate.parse(entry).atStartOfDayIn(tz),
        exitAt = exit?.let { LocalDate.parse(it).atStartOfDayIn(tz) },
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = notes,
    )
}
