package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class DetectGapsTest {

    private val tz = TimeZone.UTC
    private val now: Instant = LocalDate.parse("2026-05-31").atStartOfDayIn(tz)
    private val range = LocalDate.parse("2026-05-01")..LocalDate.parse("2026-05-31")

    @Test
    fun fullyUncoveredRangeIsOneGap() {
        val gaps = detectGaps(emptyList(), emptyList(), range, tz, now)
        assertEquals(1, gaps.size)
        assertEquals(LocalDate.parse("2026-05-01"), gaps[0].startDate)
        assertEquals(LocalDate.parse("2026-05-31"), gaps[0].endDate)
        assertEquals(31, gaps[0].dayCount)
    }

    @Test
    fun stayCoveringEntireRangeProducesNoGaps() {
        val stay = stay("2026-04-01", "2026-06-01")
        val gaps = detectGaps(listOf(stay), emptyList(), range, tz, now)
        assertTrue(gaps.isEmpty())
    }

    @Test
    fun stayInMiddleSplitsGapsBeforeAndAfter() {
        val stay = stay("2026-05-10", "2026-05-20")
        val gaps = detectGaps(listOf(stay), emptyList(), range, tz, now)
        assertEquals(2, gaps.size)
        assertEquals(LocalDate.parse("2026-05-01"), gaps[0].startDate)
        assertEquals(LocalDate.parse("2026-05-09"), gaps[0].endDate)
        assertEquals(LocalDate.parse("2026-05-21"), gaps[1].startDate)
        assertEquals(LocalDate.parse("2026-05-31"), gaps[1].endDate)
    }

    @Test
    fun geocodedPingsCloseGaps() {
        val pings = listOf(
            ping("2026-05-15", country = "DE"),
            ping("2026-05-16", country = "DE"),
        )
        val gaps = detectGaps(emptyList(), pings, range, tz, now)
        assertEquals(2, gaps.size)
        assertEquals(LocalDate.parse("2026-05-01"), gaps[0].startDate)
        assertEquals(LocalDate.parse("2026-05-14"), gaps[0].endDate)
        assertEquals(LocalDate.parse("2026-05-17"), gaps[1].startDate)
        assertEquals(LocalDate.parse("2026-05-31"), gaps[1].endDate)
    }

    @Test
    fun ungeocodedPingsDoNotCloseGaps() {
        val pings = listOf(ping("2026-05-15", country = null))
        val gaps = detectGaps(emptyList(), pings, range, tz, now)
        assertEquals(1, gaps.size)
        assertEquals(31, gaps[0].dayCount)
    }

    @Test
    fun openStayCoversThroughNow() {
        val openStay = CountryStay(
            id = 1,
            countryCode = "VN",
            entryAt = LocalDate.parse("2026-05-25").atStartOfDayIn(tz),
            exitAt = null,
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
            notes = null,
        )
        val gaps = detectGaps(listOf(openStay), emptyList(), range, tz, now)
        assertEquals(1, gaps.size)
        assertEquals(LocalDate.parse("2026-05-01"), gaps[0].startDate)
        assertEquals(LocalDate.parse("2026-05-24"), gaps[0].endDate)
    }

    @Test
    fun singleUncoveredDayIsAValidGap() {
        val stayBefore = stay("2026-05-01", "2026-05-14")
        val stayAfter = stay("2026-05-16", "2026-05-31")
        val gaps = detectGaps(listOf(stayBefore, stayAfter), emptyList(), range, tz, now)
        assertEquals(1, gaps.size)
        assertEquals(LocalDate.parse("2026-05-15"), gaps[0].startDate)
        assertEquals(LocalDate.parse("2026-05-15"), gaps[0].endDate)
        assertEquals(1, gaps[0].dayCount)
    }

    @Test
    fun stayOutsideRangeIsIgnored() {
        val stay = stay("2026-01-01", "2026-01-15")
        val gaps = detectGaps(listOf(stay), emptyList(), range, tz, now)
        assertEquals(1, gaps.size)
        assertEquals(31, gaps[0].dayCount)
    }

    private fun stay(entry: String, exit: String): CountryStay = CountryStay(
        id = 0,
        countryCode = "DE",
        entryAt = LocalDate.parse(entry).atStartOfDayIn(tz),
        exitAt = LocalDate.parse(exit).atStartOfDayIn(tz),
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
    )

    private fun ping(day: String, country: String?): LocationPing = LocationPing(
        id = 0,
        timestamp = LocalDate.parse(day).atStartOfDayIn(tz),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = null,
        countryCode = country,
        source = PingSource.GPS,
    )
}
