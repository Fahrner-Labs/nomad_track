package com.fahrnerlabs.nomadtrack.ui.model

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSelection
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentsInput
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.domain.usecase.buildVisasDocuments
import com.fahrnerlabs.nomadtrack.domain.usecase.selectVisasDocuments
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Instant

class VisasUiStateMappingTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `maps normal statuses to Good and keeps the loud document out of the sections`() {
        val currentStay = stay(1, "TH", entryDaysAgo = 22)
        val visas = listOf(
            visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(300)),
            visa(2, "JP", VisaType.TOURIST, maxStayDays = 90, isSchengen = false, validUntil = today.plusDays(202)),
        )
        val documents = listOf(
            document(3, PersonalDocumentType.RESIDENCE_PERMIT, "PT", validUntil = today.plusDays(70)),
            document(4, PersonalDocumentType.PASSPORT, "DE", validUntil = today.plusDays(900)),
        )
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = visas,
                personalDocuments = documents,
            ),
        )
        val ui = buildVisasUiState(
            selection = selectVisasDocuments(candidates),
            visas = visas,
            personalDocuments = documents,
            currentStay = currentStay,
        )

        val loud = ui.loud!!
        assertEquals(VisasDocumentSource.VISA, loud.source)
        assertEquals(1L, loud.id)
        assertEquals("Thailand", loud.countryName)
        assertEquals(DocumentKind.STAY_PERMISSION, loud.kind)
        assertEquals(StatusLevel.WARNING, loud.level)
        assertEquals(StatusLevel.WARNING, loud.stayLevel)
        assertEquals(StatusLevel.GOOD, loud.expiryLevel)
        assertEquals(300, loud.daysLeft)
        assertEquals(30, loud.maxStayDays)
        assertEquals(23, loud.daysUsedOnStay)
        assertEquals(currentStay.entryAt.toEpochMilliseconds(), loud.entryEpochMs)
        assertEquals(VisaType.TOURIST, loud.visaType)
        assertFalse(loud.isSchengenScope)
        assertNull(loud.personalDocumentType)

        assertEquals(
            listOf(
                DocumentKind.STAY_PERMISSION,
                DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA,
                DocumentKind.PASSPORT,
            ),
            ui.sections.map { it.kind },
        )
        val stay = ui.sections[0].documents.single()
        assertEquals(2L, stay.id)
        assertEquals(StatusLevel.GOOD, stay.level)
        assertEquals(StatusLevel.GOOD, stay.expiryLevel)
        assertNull(stay.daysUsedOnStay)
        assertNull(stay.entryEpochMs)

        val permit = ui.sections[1].documents.single()
        assertEquals(3L, permit.id)
        assertEquals(VisasDocumentSource.PERSONAL_DOCUMENT, permit.source)
        assertEquals("Portugal", permit.countryName)
        assertEquals(StatusLevel.WARNING, permit.level)
        assertEquals(PersonalDocumentType.RESIDENCE_PERMIT, permit.personalDocumentType)
        assertEquals(documents[0].validUntil?.toEpochMilliseconds(), permit.validUntilEpochMs)

        val passport = ui.sections[2].documents.single()
        assertEquals(4L, passport.id)
        assertEquals(StatusLevel.GOOD, passport.level)
        assertEquals(PersonalDocumentType.PASSPORT, passport.personalDocumentType)
        assertEquals(4, ui.documentCount)
        assertFalse(ui.isLoading)
    }

    @Test
    fun `maps quiet expired documents into the past group and keeps attention expired loud`() {
        val currentStay = stay(1, "TH", entryDaysAgo = 10)
        val expiredHere = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val expiredAway = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val active = visa(3, "DE", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(200))
        val visas = listOf(expiredHere, expiredAway, active)
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = visas,
                personalDocuments = emptyList(),
            ),
        )
        val ui = buildVisasUiState(
            selection = selectVisasDocuments(candidates),
            visas = visas,
            personalDocuments = emptyList(),
            currentStay = currentStay,
        )

        assertEquals(1L, ui.loud?.id)
        assertEquals(StatusLevel.DANGER, ui.loud?.level)
        assertEquals(listOf(3L), ui.sections.flatMap { it.documents }.map { it.id })
        assertEquals(listOf(2L), ui.past.map { it.id })
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, ui.past.single().expiredState)
        assertEquals(StatusLevel.GOOD, ui.past.single().level)
        assertEquals(2, ui.activeCount)
        assertEquals(3, ui.documentCount)
    }

    @Test
    fun `keeps section order when only some kinds exist and handles an empty selection`() {
        val passport = document(1, PersonalDocumentType.PASSPORT, "DE", validUntil = today.plusDays(900))
        val other = document(2, PersonalDocumentType.DRIVERS_LICENSE, "DE", validUntil = today.plusDays(900))
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = null,
                visas = emptyList(),
                personalDocuments = listOf(other, passport),
            ),
        )
        val ui = buildVisasUiState(
            selection = selectVisasDocuments(candidates),
            visas = emptyList(),
            personalDocuments = listOf(other, passport),
            currentStay = null,
        )
        assertNull(ui.loud)
        assertEquals(
            listOf(DocumentKind.PASSPORT, DocumentKind.OTHER_DOCUMENT),
            ui.sections.map { it.kind },
        )
        assertEquals(2, ui.documentCount)

        val empty = buildVisasUiState(
            selection = VisasDocumentSelection(loud = null, others = emptyList()),
            visas = emptyList(),
            personalDocuments = emptyList(),
            currentStay = null,
        )
        assertNull(empty.loud)
        assertTrue(empty.sections.isEmpty())
        assertEquals(0, empty.documentCount)
    }

    @Test
    fun `schengen row is hidden for an exempt passport and shown for others`() {
        val germanPassport = document(1, PersonalDocumentType.PASSPORT, "DE", validUntil = today.plusDays(900))
        assertNull(buildSchengenUi(emptyList(), listOf(germanPassport), today, now))

        val usPassport = document(2, PersonalDocumentType.PASSPORT, "US", validUntil = today.plusDays(900))
        val usRow = buildSchengenUi(emptyList(), listOf(usPassport), today, now)!!
        assertFalse(usRow.citizenshipUnknown)
        assertEquals(0, usRow.daysUsed)
        assertEquals(90, usRow.daysLeft)
        assertEquals(StatusLevel.NORMAL, usRow.level)
    }

    @Test
    fun `schengen row counts schengen days and marks unknown citizenship`() {
        val stay = stay(1, "DE", entryDaysAgo = 10)
        val row = buildSchengenUi(listOf(stay), emptyList(), today, now)!!
        assertTrue(row.citizenshipUnknown)
        assertEquals(11, row.daysUsed)
        assertEquals(79, row.daysLeft)
        assertEquals(StatusLevel.NORMAL, row.level)
    }

    private fun plusDays(days: Int): LocalDate = today.plusDays(days)

    private fun LocalDate.plusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() + days)

    private fun stay(id: Long, country: String, entryDaysAgo: Int): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = LocalDate.fromEpochDays(today.toEpochDays() - entryDaysAgo).atStartOfDayIn(tz),
        exitAt = null,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
    )

    private fun visa(
        id: Long,
        country: String,
        type: VisaType,
        maxStayDays: Int?,
        validUntil: LocalDate,
        isSchengen: Boolean = false,
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = if (isSchengen) VisaScope.SCHENGEN else VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = LocalDate.fromEpochDays(today.toEpochDays() - 200).atStartOfDayIn(tz),
        validUntil = validUntil.atStartOfDayIn(tz),
        maxStayDays = maxStayDays,
        multiEntry = true,
        notes = null,
        createdAt = now,
    )

    private fun document(
        id: Long,
        type: PersonalDocumentType,
        countryCode: String,
        validUntil: LocalDate?,
    ): PersonalDocument = PersonalDocument(
        id = id,
        type = type,
        countryCode = countryCode,
        documentNumber = null,
        fullName = null,
        nationality = null,
        issuedAt = null,
        validUntil = validUntil?.atStartOfDayIn(tz),
        notes = null,
        createdAt = now,
    )
}
