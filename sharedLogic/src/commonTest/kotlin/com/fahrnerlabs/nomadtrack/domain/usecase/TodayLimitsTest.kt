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
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TodayLimitsTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 14)
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `recorded days are distinct days covered in any country and never future days`() {
        val stays = listOf(
            stay(1, "DE", "2026-12-01", "2026-12-05"),
            stay(2, "TH", "2026-12-04", "2026-12-10"),
            stay(3, "DE", "2026-12-12", null),
        )
        // Dec 1-10 union of first two = 10 days (overlap Dec 4-5 once),
        // plus Dec 12-14 open stay = 3 days; Dec 11 gap is not a Recorded Day.
        assertEquals(13, countRecordedDays(stays, today, now))
    }

    @Test
    fun `recorded days do not count gaps and ignore stays after today`() {
        val stays = listOf(
            stay(1, "DE", "2026-12-01", "2026-12-03"),
            stay(2, "DE", "2026-12-10", "2026-12-20"),
        )
        // Dec 1-3 = 3; Dec 10-14 clipped to today = 5; Dec 4-9 gap and Dec 15-20 ignored.
        assertEquals(8, countRecordedDays(stays, today, now))
    }

    @Test
    fun `inside Schengen with both limits near makes Schengen the hero and 183 a compact row`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay(1, "DE", "2026-12-01", null),
                daysInCurrentCountry = 150,
                schengenDays = 78,
                recordedDays = 30,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        val selection = selectTodayHero(candidates)!!
        val hero = assertIs<TodayCandidate.Limit>(selection.hero)
        assertEquals(TodayLimitKind.SCHENGEN, hero.limitKind)
        assertEquals(StatusLevel.WARNING, hero.level)
        assertEquals(12, hero.daysLeft)
        assertEquals(today.plusDays(12), hero.consequenceDate)
        val other = assertIs<TodayCandidate.Limit>(selection.others.single())
        assertEquals(TodayLimitKind.RULE_183, other.limitKind)
        assertEquals(StatusLevel.WARNING, other.level)
        assertEquals(32, other.daysLeft)
        assertEquals("DE", other.countryCode)
        assertFalse(selection.allClear)
    }

    @Test
    fun `same level chooses the earlier consequence and a tie keeps a limit before a document`() {
        val day10 = today.plusDays(10)
        val day20 = today.plusDays(20)
        val limit = TodayCandidate.Limit(
            limitKind = TodayLimitKind.RULE_183,
            level = StatusLevel.WARNING,
            limitDays = 183,
            daysUsed = 172,
            daysLeft = 10,
            consequenceDate = day10,
            countryCode = "DE",
        )
        val laterLimit = TodayCandidate.Limit(
            limitKind = TodayLimitKind.SCHENGEN,
            level = StatusLevel.WARNING,
            limitDays = 90,
            daysUsed = 70,
            daysLeft = 20,
            consequenceDate = day20,
        )
        val document = TodayCandidate.Document(
            documentKind = TodayDocumentKind.VISA,
            id = 7,
            level = StatusLevel.WARNING,
            daysLeft = 10,
            consequenceDate = day10,
            countryCode = "JP",
        )

        assertEquals(
            limit,
            selectTodayHero(listOf(laterLimit, limit))!!.hero,
        )
        assertEquals(
            limit,
            selectTodayHero(listOf(document, limit))!!.hero,
        )
        assertEquals(
            document,
            selectTodayHero(
                listOf(
                    today.limit(TodayLimitKind.SCHENGEN, StatusLevel.WARNING, day20),
                    document,
                ),
            )!!.hero,
        )
    }

    @Test
    fun `danger beats a warning even when the warning comes sooner`() {
        val warning = today.limit(TodayLimitKind.SCHENGEN, StatusLevel.WARNING, today.plusDays(2))
        val danger = durationDocument(StatusLevel.DANGER, today.plusDays(30))
        val selection = selectTodayHero(listOf(warning, danger))!!
        assertEquals(danger, selection.hero)
        assertEquals(listOf(warning), selection.others)
    }

    @Test
    fun `outside Schengen keeps the stay permission hero and a calm Schengen no-forecast candidate`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val visa = visa(
            id = 3,
            country = "TH",
            type = VisaType.NO_VISA_REQUIRED,
            maxStayDays = 30,
            validUntil = "2027-01-31",
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 41,
                schengenDays = 41,
                recordedDays = 30,
                schengenApplies = true,
                visas = listOf(visa),
                personalDocuments = emptyList(),
            ),
        )
        val schengen = assertIs<TodayCandidate.Limit>(
            candidates.single { it is TodayCandidate.Limit && it.limitKind == TodayLimitKind.SCHENGEN },
        )
        assertEquals(StatusLevel.NORMAL, schengen.level)
        assertEquals(41, schengen.daysUsed)
        val selection = selectTodayHero(candidates)!!
        val hero = assertIs<TodayCandidate.Limit>(selection.hero)
        assertEquals(TodayLimitKind.STAY_PERMISSION, hero.limitKind)
        assertEquals(StatusLevel.WARNING, hero.level)
        assertEquals(5, hero.daysLeft)
        assertEquals(30, hero.limitDays)
        assertEquals(25, hero.daysUsed)
        assertEquals(3L, hero.visaId)
        val others = selection.others.filterIsInstance<TodayCandidate.Limit>()
        assertEquals(
            listOf(TodayLimitKind.SCHENGEN, TodayLimitKind.RULE_183),
            others.map { it.limitKind },
        )
        assertEquals(StatusLevel.NORMAL, others.last().level)
        assertEquals("TH", others.last().countryCode)
    }

    @Test
    fun `outside Schengen keeps a near Schengen count calm so the stay permission stays hero`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val visa = visa(
            id = 3,
            country = "TH",
            type = VisaType.NO_VISA_REQUIRED,
            maxStayDays = 30,
            validUntil = "2027-01-31",
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 25,
                schengenDays = 86,
                recordedDays = 30,
                schengenApplies = true,
                visas = listOf(visa),
                personalDocuments = emptyList(),
            ),
        )
        val schengen = assertIs<TodayCandidate.Limit>(
            candidates.single { it is TodayCandidate.Limit && it.limitKind == TodayLimitKind.SCHENGEN },
        )
        assertEquals(StatusLevel.NORMAL, schengen.level)
        assertEquals(86, schengen.daysUsed)
        val selection = selectTodayHero(candidates)!!
        val hero = assertIs<TodayCandidate.Limit>(selection.hero)
        assertEquals(TodayLimitKind.STAY_PERMISSION, hero.limitKind)
        assertEquals(StatusLevel.WARNING, hero.level)
    }

    @Test
    fun `outside Schengen before 14 recorded days has no Schengen candidate yet`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay(1, "TH", "2026-12-10", null),
                daysInCurrentCountry = 5,
                schengenDays = 0,
                recordedDays = 5,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        assertTrue(candidates.none { it is TodayCandidate.Limit && it.limitKind == TodayLimitKind.SCHENGEN })
    }

    @Test
    fun `Schengen does not apply to EU EEA and Swiss citizens`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay(1, "DE", "2026-12-01", null),
                daysInCurrentCountry = 150,
                schengenDays = 78,
                recordedDays = 30,
                schengenApplies = false,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        assertEquals(listOf(TodayLimitKind.RULE_183), candidates.map { (it as TodayCandidate.Limit).limitKind })
    }

    @Test
    fun `183 day rule uses the current country and caps at Warning when reached`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay(1, "TH", "2026-01-01", null),
                daysInCurrentCountry = 185,
                schengenDays = 0,
                recordedDays = 0,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        val limit = assertIs<TodayCandidate.Limit>(candidates.single())
        assertEquals(TodayLimitKind.RULE_183, limit.limitKind)
        assertEquals("TH", limit.countryCode)
        assertEquals(StatusLevel.WARNING, limit.level)
        assertEquals(183, limit.limitDays)
        assertEquals(185, limit.daysUsed)
        assertEquals(today, limit.consequenceDate)
    }

    @Test
    fun `stay permission is only used while active for the current country`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val inactive = visa(
            id = 1,
            country = "TH",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validFrom = "2026-01-01",
            validUntil = "2026-02-01",
        )
        val otherCountry = visa(
            id = 2,
            country = "JP",
            type = VisaType.TOURIST,
            maxStayDays = 90,
            validUntil = "2027-01-31",
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 10,
                schengenDays = 0,
                recordedDays = 0,
                schengenApplies = true,
                visas = listOf(inactive, otherCountry),
                personalDocuments = emptyList(),
            ),
        )
        val limits = candidates.filterIsInstance<TodayCandidate.Limit>()
        assertEquals(listOf(TodayLimitKind.RULE_183), limits.map { it.limitKind })
    }

    @Test
    fun `an overstay and a reached 183 limit keep their glossary levels`() {
        val stay = stay(1, "DE", "2026-11-01", null)
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 183,
                schengenDays = 95,
                recordedDays = 30,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        val schengen = candidates.filterIsInstance<TodayCandidate.Limit>()
            .first { it.limitKind == TodayLimitKind.SCHENGEN }
        assertEquals(StatusLevel.DANGER, schengen.level)
        assertEquals(-5, schengen.daysLeft)
        val tax = candidates.filterIsInstance<TodayCandidate.Limit>()
            .first { it.limitKind == TodayLimitKind.RULE_183 }
        assertEquals(StatusLevel.WARNING, tax.level)
        assertEquals(183, tax.daysUsed)
    }

    @Test
    fun `loud documents compete with limits and expired documents are danger`() {
        val stay = stay(1, "DE", "2026-12-01", null)
        val passport = PersonalDocument(
            id = 9,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = LocalDate(2026, 12, 4).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 10,
                schengenDays = 41,
                recordedDays = 30,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = listOf(passport),
            ),
        )
        val selection = selectTodayHero(candidates)!!
        val hero = assertIs<TodayCandidate.Document>(selection.hero)
        assertEquals(TodayDocumentKind.PERSONAL_DOCUMENT, hero.documentKind)
        assertEquals(StatusLevel.DANGER, hero.level)
        assertEquals(-10, hero.daysLeft)
        assertFalse(selection.allClear)
    }

    @Test
    fun `expired documents away from here are quiet and stay off Today`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val expiredJapanVisa = visa(
            id = 1,
            country = "JP",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = "2026-12-10",
        )
        val expiredLicence = PersonalDocument(
            id = 2,
            type = PersonalDocumentType.DRIVERS_LICENSE,
            countryCode = "JP",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = LocalDate(2026, 12, 10).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 25,
                schengenDays = 0,
                recordedDays = 25,
                schengenApplies = true,
                visas = listOf(expiredJapanVisa),
                personalDocuments = listOf(expiredLicence),
            ),
        )
        assertTrue(candidates.none { it is TodayCandidate.Document })
    }

    @Test
    fun `expired documents where the user is or is going still need attention on Today`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val expiredHere = visa(
            id = 1,
            country = "TH",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = "2026-12-10",
        )
        val expiredJapanVisa = visa(
            id = 2,
            country = "JP",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = "2026-12-10",
        )
        val trip = PlannedTrip(
            id = 1,
            countryCode = "JP",
            startDate = today.plusDays(5),
            endDate = today.plusDays(10),
            status = PlannedTripStatus.TENTATIVE,
            notes = null,
            createdAt = now,
        )
        val passport = PersonalDocument(
            id = 3,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "US",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = LocalDate(2026, 12, 10).atStartOfDayIn(tz),
            notes = null,
            createdAt = now,
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 25,
                schengenDays = 0,
                recordedDays = 25,
                schengenApplies = true,
                visas = listOf(expiredHere, expiredJapanVisa),
                personalDocuments = listOf(passport),
                plannedTrips = listOf(trip),
            ),
        )
        assertEquals(
            setOf(
                TodayDocumentKind.VISA to 1L,
                TodayDocumentKind.VISA to 2L,
                TodayDocumentKind.PERSONAL_DOCUMENT to 3L,
            ),
            candidates.filterIsInstance<TodayCandidate.Document>().map { it.documentKind to it.id }.toSet(),
        )
        assertTrue(candidates.filterIsInstance<TodayCandidate.Document>().all { it.level == StatusLevel.DANGER })
    }

    @Test
    fun `an expired document superseded by a newer valid one is not a Today candidate`() {
        val stay = stay(1, "TH", "2026-11-20", null)
        val expired = visa(
            id = 1,
            country = "TH",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validUntil = "2026-12-10",
        )
        val newer = visa(
            id = 2,
            country = "TH",
            type = VisaType.TOURIST,
            maxStayDays = 30,
            validFrom = "2026-12-01",
            validUntil = "2027-06-01",
        )
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay,
                daysInCurrentCountry = 25,
                schengenDays = 0,
                recordedDays = 25,
                schengenApplies = true,
                visas = listOf(expired, newer),
                personalDocuments = emptyList(),
            ),
        )
        assertTrue(
            candidates.filterIsInstance<TodayCandidate.Document>().none { it.id == 1L },
        )
    }

    @Test
    fun `all clear keeps the nearest calm limit as hero and flags all clear`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = stay(1, "DE", "2026-12-01", null),
                daysInCurrentCountry = 80,
                schengenDays = 41,
                recordedDays = 30,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        val selection = selectTodayHero(candidates)!!
        val hero = assertIs<TodayCandidate.Limit>(selection.hero)
        assertEquals(TodayLimitKind.SCHENGEN, hero.limitKind)
        assertEquals(StatusLevel.NORMAL, hero.level)
        assertTrue(selection.allClear)
    }

    @Test
    fun `no current stay without recorded days means no today limits`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = null,
                daysInCurrentCountry = 0,
                schengenDays = 0,
                recordedDays = 0,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        assertTrue(candidates.isEmpty())
        assertNull(selectTodayHero(candidates))
    }

    @Test
    fun `no current stay with recorded days keeps a calm Schengen no-forecast candidate`() {
        val candidates = buildTodayCandidates(
            TodayLimitInputs(
                today = today,
                now = now,
                currentStay = null,
                daysInCurrentCountry = 0,
                schengenDays = 21,
                recordedDays = 21,
                schengenApplies = true,
                visas = emptyList(),
                personalDocuments = emptyList(),
            ),
        )
        val hero = assertIs<TodayCandidate.Limit>(selectTodayHero(candidates)!!.hero)
        assertEquals(TodayLimitKind.SCHENGEN, hero.limitKind)
        assertEquals(StatusLevel.NORMAL, hero.level)
        assertEquals(21, hero.daysUsed)
        assertEquals(69, hero.daysLeft)
    }

    private fun LocalDate.limit(
        kind: TodayLimitKind,
        level: StatusLevel,
        consequenceDate: LocalDate,
    ) = TodayCandidate.Limit(
        limitKind = kind,
        level = level,
        limitDays = 183,
        daysUsed = 150,
        daysLeft = 32,
        consequenceDate = consequenceDate,
        countryCode = "DE",
    )

    private fun durationDocument(level: StatusLevel, consequenceDate: LocalDate) =
        TodayCandidate.Document(
            documentKind = TodayDocumentKind.VISA,
            id = 1,
            level = level,
            daysLeft = 21,
            consequenceDate = consequenceDate,
            countryCode = "JP",
        )

    private fun LocalDate.plusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() + days)

    private fun stay(id: Long, country: String, entry: String, exit: String?): CountryStay = CountryStay(
        id = id,
        countryCode = country,
        entryAt = LocalDate.parse(entry).atStartOfDayIn(tz),
        exitAt = exit?.let { LocalDate.parse(it).atStartOfDayIn(tz) },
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
        validFrom: String = "2026-11-01",
        validUntil: String,
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = LocalDate.parse(validFrom).atStartOfDayIn(tz),
        validUntil = LocalDate.parse(validUntil).atStartOfDayIn(tz),
        maxStayDays = maxStayDays,
        multiEntry = true,
        notes = null,
        createdAt = now,
    )
}
