package com.fahrnerlabs.nomadtrack.ui.viewmodel

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class TodayDocumentCardsTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `quiet expired personal documents are not shown on Today`() {
        val stay = CountryStay(
            id = 1,
            countryCode = "TH",
            entryAt = today.minusDays(10).atStartOfDayIn(tz),
            exitAt = null,
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
            notes = null,
        )
        val quietLicence = PersonalDocument(
            id = 1,
            type = PersonalDocumentType.DRIVERS_LICENSE,
            countryCode = "DE",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = today.plusDays(-2).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val quietSupersededPassport = PersonalDocument(
            id = 2,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "US",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = today.plusDays(-2).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val newerPassport = quietSupersededPassport.copy(
            id = 3,
            validUntil = today.plusDays(900).atStartOfDayIn(tz),
        )
        val attentionPassport = PersonalDocument(
            id = 4,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "GB",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = today.plusDays(-2).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val activePassport = PersonalDocument(
            id = 5,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = today.plusDays(900).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )

        val cards = buildTodayDocumentCards(
            documents = listOf(quietLicence, quietSupersededPassport, newerPassport, attentionPassport, activePassport),
            visas = emptyList(),
            currentStay = stay,
            plannedTrips = emptyList(),
            today = today,
            now = now,
            tz = tz,
        )

        assertEquals(listOf(3L, 4L, 5L), cards.map { it.id })
        assertFalse(cards.first { it.id == 3L }.isExpired)
        assertTrue(cards.first { it.id == 4L }.isExpired)
        assertFalse(cards.first { it.id == 5L }.isExpired)
    }

    private fun LocalDate.plusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() + days)

    private fun LocalDate.minusDays(days: Int): LocalDate = plusDays(-days)
}
