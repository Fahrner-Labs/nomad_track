package com.fahrnerlabs.nomadtrack.domain.model

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PersonalDocumentExpiryTest {

    private val berlin = TimeZone.of("Europe/Berlin")

    @Test
    fun calendarDaysAreCountedNotDurationBlocks() {
        // Regression mirror of the Visa fix: mid-day "now" must not under-count the
        // calendar days to a midnight-UTC validUntil.
        val doc = stubDoc(validUntil = Instant.parse("2026-06-20T00:00:00Z"))
        val now = Instant.parse("2026-06-18T12:00:00Z")
        assertEquals(2, doc.daysRemaining(now, berlin))
        assertFalse(doc.isExpired(now, berlin))
    }

    @Test
    fun nullValidUntilGivesNullDaysAndNotExpired() {
        val doc = stubDoc(validUntil = null)
        val now = Instant.parse("2026-06-18T12:00:00Z")
        assertNull(doc.daysRemaining(now, berlin))
        assertNull(doc.expiryDate)
        // A document with no expiry is never "expired."
        assertFalse(doc.isExpired(now, berlin))
    }

    @Test
    fun expiredDocumentReportsExpired() {
        val doc = stubDoc(validUntil = Instant.parse("2026-06-01T00:00:00Z"))
        val now = Instant.parse("2026-06-18T12:00:00Z")
        assertTrue(doc.isExpired(now, berlin))
    }

    private fun stubDoc(validUntil: Instant?): PersonalDocument = PersonalDocument(
        id = 1,
        type = PersonalDocumentType.PASSPORT,
        countryCode = "DE",
        documentNumber = "C01X12345",
        fullName = "Jane Doe",
        nationality = "DE",
        issuedAt = Instant.parse("2020-06-01T00:00:00Z"),
        validUntil = validUntil,
        notes = null,
        createdAt = Instant.parse("2020-06-01T00:00:00Z"),
    )
}
