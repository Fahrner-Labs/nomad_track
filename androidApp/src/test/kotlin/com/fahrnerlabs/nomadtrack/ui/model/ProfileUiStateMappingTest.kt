package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class ProfileUiStateMappingTest {

    private val tz = TimeZone.UTC
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `maps documents, derives citizenships and counts real crossings in this year`() {
        val documents = listOf(
            document(1, PersonalDocumentType.PASSPORT, "DE", "2027-12-14T00:00:00Z"),
            document(2, PersonalDocumentType.RESIDENCE_PERMIT, "JP", "2027-01-28T00:00:00Z"),
            document(3, PersonalDocumentType.DRIVERS_LICENSE, "DE", "2026-11-14T00:00:00Z"),
        )
        val crossings = listOf(
            crossing(1, "2026-02-01T10:00:00Z"),
            crossing(2, "2026-12-01T10:00:00Z"),
            crossing(3, "2025-12-31T10:00:00Z"),
            crossing(4, "2026-05-01T10:00:00Z", source = CrossingSource.BASELINE),
        )

        val state = buildProfileUiState(
            documents = documents,
            crossings = crossings,
            taxYearStartMonth = 1,
            now = now,
            todayZone = tz,
        )

        assertEquals(listOf(1L, 2L, 3L), state.documents.map { it.id })
        val passport = state.documents[0]
        assertEquals(PersonalDocumentType.PASSPORT, passport.type)
        assertEquals("DE", passport.countryCode)
        assertEquals("Germany", passport.countryName)
        assertEquals(365, passport.daysRemaining)
        assertFalse(passport.isExpired)
        val expired = state.documents[2]
        assertEquals(-30, expired.daysRemaining)
        assertTrue(expired.isExpired)
        assertEquals(listOf("DE"), state.citizenships)
        assertEquals(2, state.borderCrossingsThisYear)
        assertFalse(state.isLoading)
    }

    @Test
    fun `border crossings follow the configured tax-year window`() {
        val crossings = listOf(
            crossing(1, "2026-06-30T23:30:00Z"),
            crossing(2, "2026-07-01T00:30:00Z"),
            crossing(3, "2027-06-30T23:30:00Z"),
            crossing(4, "2027-07-01T00:00:00Z"),
        )

        val state = buildProfileUiState(
            documents = emptyList(),
            crossings = crossings,
            taxYearStartMonth = 7,
            now = now,
            todayZone = tz,
        )

        assertEquals(2, state.borderCrossingsThisYear)
    }

    @Test
    fun `empty data yields an empty profile with no derived citizenship or crossings`() {
        val state = buildProfileUiState(
            documents = emptyList(),
            crossings = emptyList(),
            taxYearStartMonth = 1,
            now = now,
            todayZone = tz,
        )

        assertTrue(state.documents.isEmpty())
        assertTrue(state.citizenships.isEmpty())
        assertEquals(0, state.borderCrossingsThisYear)
        assertFalse(state.isLoading)
    }

    private fun document(
        id: Long,
        type: PersonalDocumentType,
        countryCode: String,
        validUntil: String?,
    ): PersonalDocument = PersonalDocument(
        id = id,
        type = type,
        countryCode = countryCode,
        documentNumber = null,
        fullName = null,
        nationality = null,
        issuedAt = null,
        validUntil = validUntil?.let(Instant::parse),
        notes = null,
        createdAt = now,
    )

    private fun crossing(
        id: Long,
        departure: String,
        source: CrossingSource = CrossingSource.AUTO,
    ): BorderCrossing = BorderCrossing(
        id = id,
        departureAt = Instant.parse(departure),
        arrivalAt = Instant.parse(departure),
        fromCountryCode = "XX",
        toCountryCode = "DE",
        notes = null,
        source = source,
        createdAt = Instant.parse(departure),
    )
}
