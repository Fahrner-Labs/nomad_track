package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ComputePendingStayTest {

    @Test
    fun emptyPingsReturnsNull() {
        assertNull(computePendingStay(emptyList(), openStay = null))
    }

    @Test
    fun onlyUngeocodedPingsReturnsNull() {
        val pings = listOf(
            ping(t = 0.hours, country = null),
            ping(t = 6.hours, country = null),
        )
        assertNull(computePendingStay(pings, openStay = null))
    }

    @Test
    fun tailRunMatchesOpenStayReturnsNull() {
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 6.hours, country = "DE"),
        )
        assertNull(computePendingStay(pings, openStay = openStay("DE")))
    }

    @Test
    fun qualifyingRunReturnsNullBecauseDetectorWillFire() {
        // 2 pings, 6h span — meets both DEFAULT_MIN_PINGS and DEFAULT_MIN_DURATION (4h)
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 6.hours, country = "VN"),
            ping(t = 12.hours, country = "VN"),
        )
        assertNull(computePendingStay(pings, openStay = openStay("DE")))
    }

    @Test
    fun singlePingNewCountryNoOpenStayReturnsPending() {
        val pings = listOf(ping(t = 0.hours, country = "VN"))
        val result = computePendingStay(pings, openStay = null)
        assertNotNull(result)
        assertEquals("VN", result.countryCode)
        assertEquals(1, result.pingCount)
        assertEquals(epoch(0.hours), result.firstPingAt)
        assertEquals(epoch(0.hours), result.lastPingAt)
    }

    @Test
    fun singlePingNewCountryWithOpenStayReturnsPending() {
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 6.hours, country = "DE"),
            ping(t = 12.hours, country = "VN"),
        )
        val result = computePendingStay(pings, openStay = openStay("DE"))
        assertNotNull(result)
        assertEquals("VN", result.countryCode)
        assertEquals(1, result.pingCount)
        assertEquals(epoch(12.hours), result.firstPingAt)
    }

    @Test
    fun anomalousTransitPingInMiddleDoesNotPollutePendingTail() {
        // DE → AE (flight layover) → VN. Tail run is only [VN], not [AE, VN].
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 6.hours, country = "AE"),
            ping(t = 12.hours, country = "VN"),
        )
        val result = computePendingStay(pings, openStay = openStay("DE"))
        assertNotNull(result)
        assertEquals("VN", result.countryCode)
        assertEquals(1, result.pingCount)
    }

    @Test
    fun twoPingsSameCountryShortDurationReturnsPending() {
        // 2 pings spanning 2h — fails 4h min duration, so still pending
        val pings = listOf(
            ping(t = 0.hours, country = "VN"),
            ping(t = 2.hours, country = "VN"),
        )
        val result = computePendingStay(pings, openStay = null)
        assertNotNull(result)
        assertEquals("VN", result.countryCode)
        assertEquals(2, result.pingCount)
        assertEquals(epoch(0.hours), result.firstPingAt)
        assertEquals(epoch(2.hours), result.lastPingAt)
    }

    @Test
    fun tailRunReturningToOpenStayCountryReturnsNull() {
        // VN ping briefly, then back to DE — user is still in DE
        val pings = listOf(
            ping(t = 0.hours, country = "VN"),
            ping(t = 6.hours, country = "DE"),
        )
        assertNull(computePendingStay(pings, openStay = openStay("DE")))
    }

    @Test
    fun ungeocodedPingDoesNotBreakRun() {
        val pings = listOf(
            ping(t = 0.hours, country = "DE"),
            ping(t = 6.hours, country = "VN"),
            ping(t = 12.hours, country = null),
        )
        val result = computePendingStay(pings, openStay = openStay("DE"))
        assertNotNull(result)
        assertEquals("VN", result.countryCode)
        assertEquals(1, result.pingCount)
    }

    private fun ping(
        t: Duration,
        country: String?,
        lat: Double = 0.0,
        lng: Double = 0.0,
    ): LocationPing = LocationPing(
        id = 0,
        timestamp = epoch(t),
        latitude = lat,
        longitude = lng,
        accuracyMeters = 15.0,
        countryCode = country,
        source = PingSource.GPS,
    )

    private fun openStay(country: String): CountryStay = CountryStay(
        id = 1,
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
