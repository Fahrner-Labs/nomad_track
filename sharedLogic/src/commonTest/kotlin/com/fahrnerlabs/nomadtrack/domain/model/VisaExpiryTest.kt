package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class VisaExpiryTest {

    private val berlin = TimeZone.of("Europe/Berlin")

    /** validUntil for "2026-06-20" — what the Material 3 date picker stores. */
    private val visa = stubVisa(validUntil = Instant.parse("2026-06-20T00:00:00Z"))

    @Test
    fun calendarDaysAreCountedNotDurationBlocks() {
        // 14:00 local on 2026-06-18 in Berlin is 12:00 UTC. Duration to midnight-UTC
        // on 2026-06-20 is 1d 12h → legacy code returned 1. Calendar diff is 2.
        val now = Instant.parse("2026-06-18T12:00:00Z")
        assertEquals(2, visa.daysRemaining(now, berlin))
        assertFalse(visa.isExpired(now, berlin))
    }

    @Test
    fun lastDayOfValidityIsZeroNotNegative() {
        // Anywhere on the expiry calendar date itself → 0 days left, not expired.
        val midnightLocal = Instant.parse("2026-06-19T22:00:00Z") // 2026-06-20 00:00 Berlin
        val noonLocal = Instant.parse("2026-06-20T10:00:00Z") // 2026-06-20 12:00 Berlin
        assertEquals(0, visa.daysRemaining(midnightLocal, berlin))
        assertEquals(0, visa.daysRemaining(noonLocal, berlin))
        assertFalse(visa.isExpired(noonLocal, berlin))
    }

    @Test
    fun dayAfterExpiryIsNegativeAndExpired() {
        val nextDayLocal = Instant.parse("2026-06-20T22:00:00Z") // 2026-06-21 00:00 Berlin
        assertEquals(-1, visa.daysRemaining(nextDayLocal, berlin))
        assertTrue(visa.isExpired(nextDayLocal, berlin))
    }

    @Test
    fun expiryDateRoundTripsTheCalendarDateThePickerStored() {
        assertEquals("2026-06-20", visa.expiryDate.toString())
    }

    private fun stubVisa(validUntil: Instant): Visa = Visa(
        id = 1,
        countryCode = "DE",
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = Instant.parse("2026-01-01T00:00:00Z"),
        validUntil = validUntil,
        maxStayDays = null,
        multiEntry = true,
        notes = null,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
    )
}
