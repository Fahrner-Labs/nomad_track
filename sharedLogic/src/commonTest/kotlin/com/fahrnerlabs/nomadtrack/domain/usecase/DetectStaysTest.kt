package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class DetectStaysTest {

    @Test
    fun emptyPingsReturnsNoMutations() {
        val result = detectStays(pings = emptyList(), openStay = null)
        assertTrue(result.isEmpty())
    }

    @Test
    fun pingsWithoutCountryCodeAreIgnored() {
        val pings = listOf(
            ping(t = 0.hours, country = null),
            ping(t = 2.hours, country = null),
            ping(t = 4.hours, country = null),
        )
        assertTrue(detectStays(pings, openStay = null).isEmpty())
    }

    @Test
    fun nonQualifyingRunIsIgnoredAsNoise() {
        // 2 pings over 1 hour → fails min 3 pings + 4 hours
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 1.hours, country = "DE"),
        )
        assertTrue(detectStays(pings, openStay = null).isEmpty())
    }

    @Test
    fun singleQualifyingRunWithNoOpenStayOpensOne() {
        val pings = (0 until 5).map { i -> ping(t = i.hours, country = "DE") }
        val result = detectStays(pings, openStay = null)
        assertEquals(1, result.size)
        val open = assertIs<StayMutation.OpenStay>(result.single())
        assertEquals("DE", open.countryCode)
        assertEquals(epoch(0.hours), open.entryAt)
    }

    @Test
    fun singleQualifyingRunMatchingOpenStayProducesNoMutations() {
        val pings = (0 until 5).map { i -> ping(t = i.hours, country = "DE") }
        val result = detectStays(pings, openStay = openStay(country = "DE", id = 1))
        assertTrue(result.isEmpty())
    }

    @Test
    fun differentCountryRunClosesOpenStayAndOpensNew() {
        val pings = (0 until 5).map { i -> ping(t = i.hours, country = "FR", lat = 48.0, lng = 2.0) }
        val result = detectStays(pings, openStay = openStay(country = "DE", id = 99))
        assertEquals(2, result.size)

        val close = assertIs<StayMutation.CloseStay>(result[0])
        assertEquals(99L, close.stayId)
        assertEquals(epoch(0.hours), close.exitAt)
        assertEquals(48.0, close.exitLat)
        assertEquals(2.0, close.exitLng)

        val open = assertIs<StayMutation.OpenStay>(result[1])
        assertEquals("FR", open.countryCode)
        assertEquals(epoch(0.hours), open.entryAt)
    }

    @Test
    fun twoQualifyingRunsProduceClosePlusInsertClosedPlusOpen() {
        val pings = buildList {
            (0 until 5).forEach { i -> add(ping(t = i.hours, country = "FR", lat = 48.0, lng = 2.0)) }
            (5 until 10).forEach { i -> add(ping(t = i.hours, country = "IT", lat = 41.0, lng = 12.0)) }
        }
        val result = detectStays(pings, openStay = openStay(country = "DE", id = 1))
        assertEquals(3, result.size)

        val close = assertIs<StayMutation.CloseStay>(result[0])
        assertEquals(1L, close.stayId)
        assertEquals(epoch(0.hours), close.exitAt)

        val insertFr = assertIs<StayMutation.InsertClosedStay>(result[1])
        assertEquals("FR", insertFr.countryCode)
        assertEquals(epoch(0.hours), insertFr.entryAt)
        assertEquals(epoch(5.hours), insertFr.exitAt)
        assertEquals(41.0, insertFr.exitLat)
        assertEquals(12.0, insertFr.exitLng)

        val openIt = assertIs<StayMutation.OpenStay>(result[2])
        assertEquals("IT", openIt.countryCode)
        assertEquals(epoch(5.hours), openIt.entryAt)
    }

    @Test
    fun openStayContinuesThenTransitionsOnCountryChange() {
        val pings = buildList {
            (0 until 3).forEach { i -> add(ping(t = (i * 2).hours, country = "DE")) }
            (3 until 6).forEach { i -> add(ping(t = (i * 2).hours, country = "FR")) }
        }
        val result = detectStays(pings, openStay = openStay(country = "DE", id = 7))
        assertEquals(2, result.size)
        val close = assertIs<StayMutation.CloseStay>(result[0])
        assertEquals(7L, close.stayId)
        assertEquals(epoch(6.hours), close.exitAt)
        val open = assertIs<StayMutation.OpenStay>(result[1])
        assertEquals("FR", open.countryCode)
        assertEquals(epoch(6.hours), open.entryAt)
    }

    @Test
    fun ungeocodedPingsDoNotBreakARun() {
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 1.hours, country = null),
            ping(t = 2.hours, country = "DE"),
            ping(t = 3.hours, country = "DE"),
            ping(t = 4.hours, country = "DE"),
        )
        val result = detectStays(pings, openStay = null)
        val open = assertIs<StayMutation.OpenStay>(result.single())
        assertEquals("DE", open.countryCode)
    }

    @Test
    fun confidenceTiersScaleWithPingCount() {
        val low = singleOpenedFrom(pingCount = 3)
        val medium = singleOpenedFrom(pingCount = 5)
        val high = singleOpenedFrom(pingCount = 10)

        assertEquals(StayConfidence.LOW, low.confidence)
        assertEquals(StayConfidence.MEDIUM, medium.confidence)
        assertEquals(StayConfidence.HIGH, high.confidence)
    }

    private fun singleOpenedFrom(pingCount: Int): StayMutation.OpenStay {
        val pings = (0 until pingCount).map { i ->
            ping(t = (i * 2).hours, country = "DE")
        }
        return assertIs(detectStays(pings, openStay = null).single())
    }

    private fun ping(
        t: Duration,
        country: String?,
        lat: Double = 50.0,
        lng: Double = 10.0,
    ): LocationPing = LocationPing(
        id = 0,
        timestamp = epoch(t),
        latitude = lat,
        longitude = lng,
        accuracyMeters = 15.0,
        countryCode = country,
        source = PingSource.GPS,
    )

    private fun openStay(country: String, id: Long): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = epoch(0.hours),
        exitAt = null,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
    )

    private fun epoch(offset: Duration): Instant =
        Instant.fromEpochMilliseconds(offset.inWholeMilliseconds)
}
