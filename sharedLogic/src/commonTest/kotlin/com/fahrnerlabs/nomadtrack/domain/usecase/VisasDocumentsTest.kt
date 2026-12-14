package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class VisasDocumentsTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `builds a candidate for every visa and personal document with derived kinds`() {
        val visas = listOf(
            visa(1, "JP", VisaType.TOURIST, maxStayDays = null, validUntil = plusDays(60)),
            visa(2, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = plusDays(60)),
            visa(3, "PT", VisaType.WORK, maxStayDays = 365, validUntil = plusDays(300)),
        )
        val documents = listOf(
            document(10, PersonalDocumentType.PASSPORT, validUntil = plusDays(900)),
            document(11, PersonalDocumentType.RESIDENCE_PERMIT, validUntil = plusDays(300)),
            document(12, PersonalDocumentType.DRIVERS_LICENSE, validUntil = plusDays(300)),
            document(13, PersonalDocumentType.PASSPORT, validUntil = null),
        )

        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = null,
                visas = visas,
                personalDocuments = documents,
            ),
        )

        assertEquals(
            listOf(
                Triple(VisasDocumentSource.VISA, 1L, DocumentKind.OTHER_DOCUMENT),
                Triple(VisasDocumentSource.VISA, 2L, DocumentKind.STAY_PERMISSION),
                Triple(VisasDocumentSource.VISA, 3L, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
                Triple(VisasDocumentSource.PERSONAL_DOCUMENT, 10L, DocumentKind.PASSPORT),
                Triple(VisasDocumentSource.PERSONAL_DOCUMENT, 11L, DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA),
                Triple(VisasDocumentSource.PERSONAL_DOCUMENT, 12L, DocumentKind.OTHER_DOCUMENT),
                Triple(VisasDocumentSource.PERSONAL_DOCUMENT, 13L, DocumentKind.PASSPORT),
            ),
            candidates.map { Triple(it.source, it.id, it.kind) },
        )
        val noExpiry = candidates.last()
        assertNull(noExpiry.daysUntilExpiry)
        assertEquals(StatusLevel.NORMAL, noExpiry.level)
    }

    @Test
    fun `document statuses use the shared thresholds by type`() {
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = null,
                visas = listOf(
                    visa(1, "PT", VisaType.WORK, maxStayDays = 365, validUntil = plusDays(40)),
                    visa(2, "JP", VisaType.TOURIST, maxStayDays = null, validUntil = plusDays(30)),
                ),
                personalDocuments = listOf(
                    document(10, PersonalDocumentType.PASSPORT, validUntil = plusDays(150)),
                    document(11, PersonalDocumentType.PASSPORT, validUntil = plusDays(90)),
                    document(12, PersonalDocumentType.RESIDENCE_PERMIT, validUntil = plusDays(70)),
                    document(13, PersonalDocumentType.DRIVERS_LICENSE, validUntil = plusDays(30)),
                ),
            ),
        )
        val byId = candidates.associateBy { it.id }

        assertEquals(StatusLevel.DANGER, byId.getValue(1L).level)
        assertEquals(StatusLevel.DANGER, byId.getValue(2L).level)
        val passportWarning = byId.getValue(10L)
        assertEquals(DocumentKind.PASSPORT, passportWarning.kind)
        assertEquals(StatusLevel.WARNING, passportWarning.level)
        assertEquals(StatusLevel.WARNING, passportWarning.expiryLevel)
        assertEquals(today.plusDays(150), passportWarning.consequenceDate)
        assertEquals(StatusLevel.DANGER, byId.getValue(11L).level)
        val residenceWarning = byId.getValue(12L)
        assertEquals(DocumentKind.RESIDENCE_PERMIT_OR_LONG_TERM_VISA, residenceWarning.kind)
        assertEquals(StatusLevel.WARNING, residenceWarning.level)
        assertEquals(StatusLevel.DANGER, byId.getValue(13L).level)
    }

    @Test
    fun `stay permission counts recorded days in the covered country while active`() {
        val stayVisa = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = plusDays(300))
        val currentStay = stay(1, "TH", entryDaysAgo = 22)

        val warning = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = listOf(stayVisa),
                personalDocuments = emptyList(),
            ),
        ).single()

        assertEquals(DocumentKind.STAY_PERMISSION, warning.kind)
        assertEquals(StatusLevel.WARNING, warning.level)
        assertEquals(StatusLevel.NORMAL, warning.expiryLevel)
        assertEquals(StatusLevel.WARNING, warning.stayLevel)
        assertEquals(23, warning.daysUsedOnStay)
        assertEquals(7, warning.daysUntilStayLimit)
        assertEquals(today.plusDays(7), warning.consequenceDate)

        val otherCountry = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = stay(1, "DE", entryDaysAgo = 10),
                visas = listOf(stayVisa),
                personalDocuments = emptyList(),
            ),
        ).single()
        assertNull(otherCountry.daysUsedOnStay)
        assertNull(otherCountry.stayLevel)
        assertEquals(StatusLevel.NORMAL, otherCountry.level)

        val overstay = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = stay(1, "TH", entryDaysAgo = 30),
                visas = listOf(stayVisa),
                personalDocuments = emptyList(),
            ),
        ).single()
        assertEquals(StatusLevel.DANGER, overstay.level)
        assertEquals(StatusLevel.DANGER, overstay.stayLevel)
        assertEquals(31, overstay.daysUsedOnStay)
        assertEquals(-1, overstay.daysUntilStayLimit)
        assertEquals(today, overstay.consequenceDate)
    }

    @Test
    fun `stay permission takes the worse of the stay countdown and the expiry line`() {
        val currentStay = stay(1, "TH", entryDaysAgo = 0)
        val expiryWarning = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = listOf(visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = plusDays(80))),
                personalDocuments = emptyList(),
            ),
        ).single()
        assertEquals(StatusLevel.NORMAL, expiryWarning.stayLevel)
        assertEquals(StatusLevel.WARNING, expiryWarning.expiryLevel)
        assertEquals(StatusLevel.WARNING, expiryWarning.level)
        assertEquals(today.plusDays(80), expiryWarning.consequenceDate)

        val expiryDanger = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = listOf(visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = plusDays(40))),
                personalDocuments = emptyList(),
            ),
        ).single()
        assertEquals(StatusLevel.DANGER, expiryDanger.expiryLevel)
        assertEquals(StatusLevel.DANGER, expiryDanger.level)
        assertEquals(today.plusDays(40), expiryDanger.consequenceDate)

        val inactive = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                tz = tz,
                currentStay = currentStay,
                visas = listOf(visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = plusDays(-10))),
                personalDocuments = emptyList(),
            ),
        ).single()
        assertNull(inactive.daysUsedOnStay)
        assertEquals(StatusLevel.DANGER, inactive.expiryLevel)
        assertEquals(StatusLevel.DANGER, inactive.level)
    }

    @Test
    fun `selection keeps only a warning or danger as the loud element`() {
        val normal = candidate(VisasDocumentSource.PERSONAL_DOCUMENT, 1, DocumentKind.PASSPORT, StatusLevel.NORMAL, 100)
        val empty = selectVisasDocuments(listOf(normal))
        assertNull(empty.loud)
        assertEquals(listOf(normal), empty.others)

        val warning = candidate(VisasDocumentSource.PERSONAL_DOCUMENT, 2, DocumentKind.PASSPORT, StatusLevel.WARNING, 2)
        val danger = candidate(VisasDocumentSource.PERSONAL_DOCUMENT, 3, DocumentKind.PASSPORT, StatusLevel.DANGER, 30)
        val selected = selectVisasDocuments(listOf(normal, warning, danger))
        assertEquals(danger, selected.loud)
        assertEquals(listOf(warning, normal), selected.others)
    }

    @Test
    fun `same level chooses the earliest consequence and a tie keeps the stay permission before a document`() {
        val day10 = today.plusDays(10)
        val day20 = today.plusDays(20)
        val stayPermission = candidate(
            VisasDocumentSource.VISA,
            1,
            DocumentKind.STAY_PERMISSION,
            StatusLevel.WARNING,
            consequenceDate = day10,
        )
        val laterDocument = candidate(
            VisasDocumentSource.PERSONAL_DOCUMENT,
            2,
            DocumentKind.PASSPORT,
            StatusLevel.WARNING,
            consequenceDate = day20,
        )
        val tiedDocument = candidate(
            VisasDocumentSource.PERSONAL_DOCUMENT,
            3,
            DocumentKind.PASSPORT,
            StatusLevel.WARNING,
            consequenceDate = day10,
        )

        assertEquals(stayPermission, selectVisasDocuments(listOf(laterDocument, stayPermission)).loud)
        assertEquals(stayPermission, selectVisasDocuments(listOf(tiedDocument, stayPermission)).loud)
        assertEquals(tiedDocument, selectVisasDocuments(listOf(laterDocument, tiedDocument)).loud)
    }

    private fun candidate(
        source: VisasDocumentSource,
        id: Long,
        kind: DocumentKind,
        level: StatusLevel,
        daysLeft: Int = 10,
        consequenceDate: LocalDate = today.plusDays(daysLeft),
    ) = VisasDocumentCandidate(
        source = source,
        id = id,
        countryCode = "DE",
        kind = kind,
        level = level,
        expiryLevel = level,
        daysUntilExpiry = daysLeft,
        consequenceDate = consequenceDate,
    )

    private fun plusDays(days: Int): LocalDate = today.plusDays(days)

    private fun LocalDate.plusDays(days: Int): LocalDate = LocalDate.fromEpochDays(toEpochDays() + days)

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
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = VisaScope.SINGLE,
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
        validUntil: LocalDate?,
    ): PersonalDocument = PersonalDocument(
        id = id,
        type = type,
        countryCode = "DE",
        documentNumber = null,
        fullName = null,
        nationality = null,
        issuedAt = null,
        validUntil = validUntil?.atStartOfDayIn(tz),
        notes = null,
        createdAt = now,
    )
}
