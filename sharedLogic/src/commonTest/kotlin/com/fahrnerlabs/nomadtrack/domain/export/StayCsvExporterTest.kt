package com.fahrnerlabs.nomadtrack.domain.export

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import com.fahrnerlabs.nomadtrack.domain.model.CountryCatalog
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
        StayCsvExporter.write(emptyList(), sb, now)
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
            nowForOpenStays = now,
        )
        val row = sb.toString().lines()[1].split(',')
        assertEquals("1", row[0])
        assertEquals("DE", row[1])
        // Locale-independent: nameFor localizes via platform ICU on JVM/Android.
        assertEquals(CountryCatalog.nameFor("DE"), row[2])
        assertEquals("2026-03-01", row[3])
        assertEquals("00:00:00", row[4])
        assertEquals("2026-03-15", row[5])
        assertEquals("00:00:00", row[6])
        assertEquals("15", row[7])
        assertEquals("HIGH", row[8])
        assertEquals("UTC", row[10])
    }

    @Test
    fun stayWithoutCaptureZoneUsesCountryZone() {
        // §1.10: a legacy stay (no capture zone) buckets in the country's
        // representative zone — Europe/Berlin for DE, so a UTC-midnight entry
        // renders as 01:00 local and the row is self-describing via the
        // attribution_tz column. Reproducible anywhere.
        val legacy = stay(id = 9, country = "DE", entry = "2026-03-01", exit = "2026-03-15")
            .copy(tz = null)
        val sb = StringBuilder()
        StayCsvExporter.write(stays = listOf(legacy), output = sb, nowForOpenStays = now)
        val row = sb.toString().lines()[1].split(',')
        assertEquals("2026-03-01", row[3])
        assertEquals("01:00:00", row[4])
        assertEquals("Europe/Berlin", row[10])
    }

    @Test
    fun openStayHasBlankExitColumnsButDurationToNow() {
        val sb = StringBuilder()
        StayCsvExporter.write(
            stays = listOf(stay(id = 2, country = "DE", entry = "2026-06-01", exit = null)),
            output = sb,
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
        // AUTO stays use the capture zone: pin UTC so time columns stay literal.
        tz = "UTC",
    )
}
