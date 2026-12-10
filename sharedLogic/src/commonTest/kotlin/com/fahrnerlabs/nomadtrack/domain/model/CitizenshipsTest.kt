package com.fahrnerlabs.nomadtrack.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class CitizenshipsTest {

    private val now = Instant.fromEpochMilliseconds(1_800_000_000_000) // 2027-01-15

    private fun doc(
        type: PersonalDocumentType,
        country: String,
        validUntil: Instant? = null,
        id: Long = country.hashCode().toLong(),
    ) = PersonalDocument(
        id = id,
        type = type,
        countryCode = country,
        documentNumber = null,
        fullName = null,
        nationality = null,
        issuedAt = null,
        validUntil = validUntil,
        notes = null,
        createdAt = Instant.fromEpochMilliseconds(0),
    )

    // ---- derivation ----

    @Test
    fun `derives from valid passports and id cards only`() {
        val docs = listOf(
            doc(PersonalDocumentType.PASSPORT, "DE"),
            doc(PersonalDocumentType.ID_CARD, "US"),
            doc(PersonalDocumentType.DRIVERS_LICENSE, "TH"), // proves nothing
            doc(PersonalDocumentType.RESIDENCE_PERMIT, "VN"), // host country, not citizenship
            doc(PersonalDocumentType.OTHER, "JP"),
        )
        assertEquals(setOf("DE", "US"), deriveCitizenships(docs, now))
    }

    @Test
    fun `expired documents drop out and no-expiry documents count`() {
        val docs = listOf(
            doc(PersonalDocumentType.PASSPORT, "DE", validUntil = now - kotlin.time.Duration.parse("1d")),
            doc(PersonalDocumentType.PASSPORT, "US", validUntil = now + kotlin.time.Duration.parse("1d")),
            doc(PersonalDocumentType.ID_CARD, "AT", validUntil = null),
        )
        assertEquals(setOf("US", "AT"), deriveCitizenships(docs, now))
    }

    @Test
    fun `duplicate countries collapse and codes normalize`() {
        val docs = listOf(
            doc(PersonalDocumentType.PASSPORT, "de", id = 1),
            doc(PersonalDocumentType.ID_CARD, " DE ", id = 2),
        )
        assertEquals(setOf("DE"), deriveCitizenships(docs, now))
    }

    @Test
    fun `no documents means no citizenships`() {
        assertEquals(emptySet(), deriveCitizenships(emptyList(), now))
    }

    // ---- exemption ----

    @Test
    fun `EU EEA and CH citizenships are Schengen-exempt and others are not`() {
        assertTrue(isSchengenExempt(setOf("DE")))
        assertTrue(isSchengenExempt(setOf("IE"))) // EU but not Schengen — still exempt
        assertTrue(isSchengenExempt(setOf("NO"))) // EEA
        assertTrue(isSchengenExempt(setOf("CH")))
        assertTrue(isSchengenExempt(setOf("US", "DE"))) // dual — any exempt passport wins
        assertFalse(isSchengenExempt(setOf("US")))
        assertFalse(isSchengenExempt(setOf("GB"))) // post-Brexit
        assertFalse(isSchengenExempt(emptySet()))
    }

    // ---- visa relevance ----

    @Test
    fun `no visa for citizenship countries`() {
        assertFalse(visaRequiredFor("US", setOf("US")))
        assertTrue(visaRequiredFor("US", setOf("DE")))
    }

    @Test
    fun `exempt citizens need no visa anywhere in Schengen`() {
        assertFalse(visaRequiredFor("FR", setOf("DE")))
        assertFalse(visaRequiredFor("AT", setOf("IE")))
        // ...but still outside it.
        assertTrue(visaRequiredFor("VN", setOf("DE")))
        assertTrue(visaRequiredFor("US", setOf("DE")))
    }

    @Test
    fun `non-exempt citizens need visas in Schengen countries other than their own`() {
        assertTrue(visaRequiredFor("FR", setOf("US")))
        assertTrue(visaRequiredFor("DE", emptySet()))
    }
}
