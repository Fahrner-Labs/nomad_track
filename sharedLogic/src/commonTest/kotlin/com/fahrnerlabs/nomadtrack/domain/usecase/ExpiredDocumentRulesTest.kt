package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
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

class ExpiredDocumentRulesTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 14)
    private val now = kotlin.time.Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `expired stay permission is attention when in the country and quiet elsewhere`() {
        val expired = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))

        val here = build(
            currentStay = stay("TH"),
            visas = listOf(expired),
        ).single()
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, here.expiredState)
        assertEquals(StatusLevel.DANGER, here.level)

        val elsewhere = build(
            currentStay = stay("DE"),
            visas = listOf(expired),
        ).single()
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, elsewhere.expiredState)
        assertEquals(StatusLevel.NORMAL, elsewhere.level)
        assertNull(elsewhere.stayLevel)
    }

    @Test
    fun `planned trips that have not ended make an expired stay permission attention`() {
        val expired = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))

        listOf(PlannedTripStatus.TENTATIVE, PlannedTripStatus.BOOKED).forEach { status ->
            val future = ticketedTrip("TH", start = today.plusDays(5), end = today.plusDays(10), status = status)
            assertEquals(
                ExpiredDocumentState.NEEDS_ATTENTION,
                build(currentStay = stay("DE"), visas = listOf(expired), plannedTrips = listOf(future)).single().expiredState,
                "$status future trip",
            )
        }

        val underWay = ticketedTrip("TH", start = today.plusDays(-2), end = today)
        assertEquals(
            ExpiredDocumentState.NEEDS_ATTENTION,
            build(currentStay = stay("DE"), visas = listOf(expired), plannedTrips = listOf(underWay)).single().expiredState,
        )

        val endedYesterday = ticketedTrip("TH", start = today.plusDays(-10), end = today.plusDays(-1))
        assertEquals(
            ExpiredDocumentState.QUIET_NOT_RELEVANT,
            build(currentStay = stay("DE"), visas = listOf(expired), plannedTrips = listOf(endedYesterday)).single().expiredState,
        )
    }

    @Test
    fun `residence permits and long-term visas follow the country rule`() {
        val expiredVisa = visa(1, "PT", VisaType.WORK, maxStayDays = 365, validUntil = today.plusDays(-2))
        val expiredDocument = document(2, PersonalDocumentType.RESIDENCE_PERMIT, "PT", today.plusDays(-2))

        val hereVisa = build(currentStay = stay("PT"), visas = listOf(expiredVisa)).single()
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, hereVisa.expiredState)
        val hereDocument = build(currentStay = stay("PT"), personalDocuments = listOf(expiredDocument)).single()
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, hereDocument.expiredState)

        val awayVisa = build(currentStay = stay("DE"), visas = listOf(expiredVisa)).single()
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, awayVisa.expiredState)
        val awayDocument = build(currentStay = stay("DE"), personalDocuments = listOf(expiredDocument)).single()
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, awayDocument.expiredState)
    }

    @Test
    fun `passport and ID card are attention anywhere while driving licence and other follow the country rule`() {
        val passport = document(1, PersonalDocumentType.PASSPORT, "US", today.plusDays(-2))
        val idCard = document(2, PersonalDocumentType.ID_CARD, "US", today.plusDays(-2))
        val licence = document(3, PersonalDocumentType.DRIVERS_LICENSE, "US", today.plusDays(-2))
        val other = document(4, PersonalDocumentType.OTHER, "US", today.plusDays(-2))

        val candidates = build(
            currentStay = stay("TH"),
            personalDocuments = listOf(passport, idCard, licence, other),
        ).associateBy { it.id }
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(1L).expiredState)
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(2L).expiredState)
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, candidates.getValue(3L).expiredState)
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, candidates.getValue(4L).expiredState)

        val inUs = build(
            currentStay = stay("US"),
            personalDocuments = listOf(licence, other),
        ).associateBy { it.id }
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, inUs.getValue(3L).expiredState)
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, inUs.getValue(4L).expiredState)
    }

    @Test
    fun `a newer valid document makes the expired older one quiet superseded`() {
        val older = visa(1, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val newer = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(300))

        val candidates = build(currentStay = stay("JP"), visas = listOf(older, newer)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, candidates.getValue(1L).expiredState)
        assertEquals(StatusLevel.NORMAL, candidates.getValue(1L).level)
        assertNull(candidates.getValue(2L).expiredState)
    }

    @Test
    fun `a newer item that starts in two weeks does not supersede the expired one yet`() {
        val older = visa(1, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val newer = visa(
            2,
            "JP",
            VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = today.plusDays(300),
            validFrom = today.plusDays(14),
        )

        val candidates = build(currentStay = stay("JP"), visas = listOf(older, newer)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(1L).expiredState)
        assertEquals(StatusLevel.DANGER, candidates.getValue(1L).level)
        assertNull(candidates.getValue(2L).expiredState)
    }

    @Test
    fun `a valid newer document supersedes when a later-expiring item has not started yet`() {
        val expired = visa(1, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val validNow = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(90))
        val startsLater = visa(
            3,
            "JP",
            VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = today.plusDays(365),
            validFrom = today.plusDays(14),
        )

        val candidates = build(currentStay = stay("JP"), visas = listOf(expired, validNow, startsLater))
            .associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, candidates.getValue(1L).expiredState)
        assertEquals(StatusLevel.NORMAL, candidates.getValue(1L).level)
        assertNull(candidates.getValue(2L).expiredState)
        assertNull(candidates.getValue(3L).expiredState)
    }

    @Test
    fun `in a chain only the latest expired item needs attention and older ones are superseded`() {
        val oldest = visa(1, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-60))
        val latest = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))

        val candidates = build(currentStay = stay("JP"), visas = listOf(oldest, latest)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, candidates.getValue(1L).expiredState)
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(2L).expiredState)
    }

    @Test
    fun `equal expiry dates mean neither item is newer`() {
        val first = visa(1, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val second = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))

        val candidates = build(currentStay = stay("JP"), visas = listOf(first, second)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(1L).expiredState)
        assertEquals(ExpiredDocumentState.NEEDS_ATTENTION, candidates.getValue(2L).expiredState)
    }

    @Test
    fun `comparison covers visas and personal documents of the same kind and country`() {
        val expiredVisa = visa(1, "PT", VisaType.WORK, maxStayDays = 365, validUntil = today.plusDays(-2))
        val newerPermit = document(2, PersonalDocumentType.RESIDENCE_PERMIT, "PT", today.plusDays(300))

        val candidates = build(
            currentStay = stay("PT"),
            visas = listOf(expiredVisa),
            personalDocuments = listOf(newerPermit),
        ).associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, candidates.getValue(1L).expiredState)

        val expiredPassport = document(3, PersonalDocumentType.PASSPORT, "US", today.plusDays(-2))
        val newerPassport = document(4, PersonalDocumentType.PASSPORT, "US", today.plusDays(900))
        val passports = build(personalDocuments = listOf(expiredPassport, newerPassport)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, passports.getValue(3L).expiredState)
    }

    @Test
    fun `a Schengen-scope visa covers every Schengen country and matches newer Schengen visas`() {
        val expired = visa(
            1,
            "FR",
            VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = today.plusDays(-2),
            scope = VisaScope.SCHENGEN,
        )

        assertEquals(
            ExpiredDocumentState.NEEDS_ATTENTION,
            build(currentStay = stay("DE"), visas = listOf(expired)).single().expiredState,
        )
        val plannedSpain = ticketedTrip("ES", today.plusDays(5), today.plusDays(10))
        assertEquals(
            ExpiredDocumentState.NEEDS_ATTENTION,
            build(currentStay = stay("TH"), visas = listOf(expired), plannedTrips = listOf(plannedSpain)).single().expiredState,
        )
        assertEquals(
            ExpiredDocumentState.QUIET_NOT_RELEVANT,
            build(currentStay = stay("TH"), visas = listOf(expired)).single().expiredState,
        )

        val newerSchengen = visa(
            2,
            "DE",
            VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = today.plusDays(300),
            scope = VisaScope.SCHENGEN,
        )
        val superseded = build(currentStay = stay("DE"), visas = listOf(expired, newerSchengen)).associateBy { it.id }
        assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, superseded.getValue(1L).expiredState)
    }

    @Test
    fun `the expiry date itself is still danger and quiet starts the next day`() {
        val expiryToday = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today)
        val candidate = build(currentStay = stay("TH"), visas = listOf(expiryToday)).single()
        assertNull(candidate.expiredState)
        assertEquals(StatusLevel.DANGER, candidate.level)
        assertEquals(0, candidate.daysUntilExpiry)
    }

    @Test
    fun `documents without an expiry date are unchanged`() {
        val noExpiry = document(1, PersonalDocumentType.PASSPORT, "US", validUntil = null)
        val candidate = build(personalDocuments = listOf(noExpiry)).single()
        assertNull(candidate.expiredState)
        assertEquals(StatusLevel.NORMAL, candidate.level)
    }

    @Test
    fun `selection puts quiet history aside and keeps attention expired as the loud element`() {
        val expiredHere = visa(1, "TH", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val expiredAway = visa(2, "JP", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(-2))
        val active = visa(3, "DE", VisaType.TOURIST, maxStayDays = 30, validUntil = today.plusDays(100))

        val selection = selectVisasDocuments(
            build(currentStay = stay("TH"), visas = listOf(expiredHere, expiredAway, active)),
        )
        assertEquals(1L, selection.loud?.id)
        assertEquals(listOf(3L), selection.others.map { it.id })
        assertEquals(listOf(2L), selection.past.map { it.id })
        assertEquals(ExpiredDocumentState.QUIET_NOT_RELEVANT, selection.past.single().expiredState)
    }

    private fun build(
        currentStay: CountryStay? = null,
        visas: List<Visa> = emptyList(),
        personalDocuments: List<PersonalDocument> = emptyList(),
        plannedTrips: List<PlannedTrip> = emptyList(),
    ): List<VisasDocumentCandidate> = buildVisasDocuments(
        VisasDocumentsInput(
            today = today,
            now = now,
            tz = tz,
            currentStay = currentStay,
            visas = visas,
            personalDocuments = personalDocuments,
            plannedTrips = plannedTrips,
        ),
    )

    private fun LocalDate.plusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() + days)

    private fun stay(country: String): CountryStay = CountryStay(
        id = 1,
        countryCode = country,
        entryAt = today.minusDays(10).atStartOfDayIn(tz),
        exitAt = null,
        entryLat = null,
        entryLng = null,
        exitLat = null,
        exitLng = null,
        confidence = StayConfidence.HIGH,
        notes = null,
    )

    private fun LocalDate.minusDays(days: Int): LocalDate = plusDays(-days)

    private fun ticketedTrip(
        country: String,
        start: LocalDate,
        end: LocalDate,
        status: PlannedTripStatus = PlannedTripStatus.BOOKED,
    ): PlannedTrip = PlannedTrip(
        id = 1,
        countryCode = country,
        startDate = start,
        endDate = end,
        status = status,
        notes = null,
        createdAt = now,
    )

    private fun visa(
        id: Long,
        country: String,
        type: VisaType,
        maxStayDays: Int?,
        validUntil: LocalDate,
        validFrom: LocalDate = today.minusDays(200),
        scope: VisaScope = VisaScope.SINGLE,
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = scope,
        documentNumber = null,
        issuedAt = null,
        validFrom = validFrom.atStartOfDayIn(tz),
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
