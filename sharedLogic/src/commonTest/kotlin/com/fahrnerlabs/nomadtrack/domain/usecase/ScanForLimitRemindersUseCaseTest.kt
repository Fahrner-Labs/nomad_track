package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ScanForLimitRemindersUseCaseTest {

    private val now = Instant.parse("2026-12-14T12:00:00Z")

    @Test
    fun `no current stay produces no reminders`() = runTest {
        val store = InMemoryLimitReminderStore()
        val reminders = scan(stays = emptyList(), store = store)
        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `Schengen fires warning seven days danger and reached once each`() = runTest {
        // Entry 28 Sep: 78 days used on 14 Dec, 84 on 20 Dec, 87 on 23 Dec, 91 on 27 Dec.
        val stays = listOf(stay(1, "DE", "2026-09-28"))
        val store = InMemoryLimitReminderStore()

        val warning = scan(stays = stays, now = now, store = store)
        assertEquals(1, warning.size)
        assertEquals(LimitReminderKind.SCHENGEN, warning.single().kind)
        assertEquals(LimitReminderStepKind.WARNING, warning.single().stepKind)
        assertNull(warning.single().countryCode)
        assertNull(warning.single().visaId)
        assertEquals(90, warning.single().limitDays)
        assertEquals(78, warning.single().daysUsed)
        assertEquals(12, warning.single().daysLeft)
        assertTrue(scan(stays = stays, now = now, store = store).isEmpty(), "dedupe on rescan")

        val seven = scan(stays = stays, now = Instant.parse("2026-12-20T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.SEVEN_DAYS, seven.single().stepKind)
        assertEquals(84, seven.single().daysUsed)
        assertEquals(6, seven.single().daysLeft)

        val danger = scan(stays = stays, now = Instant.parse("2026-12-23T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.DANGER, danger.single().stepKind)
        assertEquals(87, danger.single().daysUsed)
        assertEquals(3, danger.single().daysLeft)

        val reached = scan(stays = stays, now = Instant.parse("2026-12-27T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.REACHED, reached.single().stepKind)
        assertEquals(91, reached.single().daysUsed)
        assertEquals(-1, reached.single().daysLeft)
    }

    @Test
    fun `183 day rule fires warning seven days and limit reached with no danger step`() = runTest {
        // Entry 9 Apr 2026: 146 days used on 1 Sep, 175 on 30 Sep, 183 on 8 Oct.
        val stays = listOf(stay(1, "TH", "2026-04-09"))
        val store = InMemoryLimitReminderStore()

        val warning = scan(stays = stays, now = Instant.parse("2026-09-01T12:00:00Z"), store = store)
        assertEquals(1, warning.size)
        assertEquals(LimitReminderKind.TAX_183, warning.single().kind)
        assertEquals(LimitReminderStepKind.WARNING, warning.single().stepKind)
        assertEquals("TH", warning.single().countryCode)
        assertEquals(183, warning.single().limitDays)
        assertEquals(146, warning.single().daysUsed)
        assertEquals(36, warning.single().daysLeft)
        assertTrue(scan(stays = stays, now = Instant.parse("2026-09-01T12:00:00Z"), store = store).isEmpty())

        val seven = scan(stays = stays, now = Instant.parse("2026-09-30T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.SEVEN_DAYS, seven.single().stepKind)
        assertEquals(175, seven.single().daysUsed)
        assertEquals(7, seven.single().daysLeft)

        val reached = scan(stays = stays, now = Instant.parse("2026-10-08T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.REACHED, reached.single().stepKind)
        assertEquals(183, reached.single().daysUsed)
    }

    @Test
    fun `stay permission counts the current stay and follows warning danger and reached`() = runTest {
        // Entry 20 Nov: day 25 on 14 Dec, day 28 on 17 Dec, day 30 on 19 Dec, day 31 on 20 Dec.
        val stays = listOf(stay(1, "TH", "2026-11-20"))
        val visas = listOf(
            visa(id = 3, country = "TH", type = VisaType.NO_VISA_REQUIRED, maxStayDays = 30),
        )
        val store = InMemoryLimitReminderStore()

        val warning = scan(stays = stays, visas = visas, now = now, store = store)
        assertEquals(1, warning.size)
        assertEquals(LimitReminderKind.STAY_PERMISSION, warning.single().kind)
        assertEquals(LimitReminderStepKind.WARNING, warning.single().stepKind)
        assertEquals("TH", warning.single().countryCode)
        assertEquals(3L, warning.single().visaId)
        assertEquals(30, warning.single().limitDays)
        assertEquals(25, warning.single().daysUsed)
        assertEquals(5, warning.single().daysLeft)
        assertTrue(scan(stays = stays, visas = visas, now = now, store = store).isEmpty())

        val danger = scan(stays = stays, visas = visas, now = Instant.parse("2026-12-17T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.DANGER, danger.single().stepKind)
        assertEquals(28, danger.single().daysUsed)
        assertEquals(2, danger.single().daysLeft)

        val reached = scan(stays = stays, visas = visas, now = Instant.parse("2026-12-19T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.REACHED, reached.single().stepKind)
        assertEquals(30, reached.single().daysUsed)
        assertEquals(0, reached.single().daysLeft)

        assertTrue(
            scan(stays = stays, visas = visas, now = Instant.parse("2026-12-20T12:00:00Z"), store = store).isEmpty(),
            "crossing into overstay after the reached step was sent does not replay the step",
        )

        val overstay = scan(
            stays = stays,
            visas = visas,
            now = Instant.parse("2026-12-20T12:00:00Z"),
            store = InMemoryLimitReminderStore(),
        )
        assertEquals(LimitReminderStepKind.REACHED, overstay.single().stepKind)
        assertEquals(31, overstay.single().daysUsed)
        assertEquals(-1, overstay.single().daysLeft)
    }

    @Test
    fun `tax year roll resets the marker and fires the new period's warning`() = runTest {
        val stays = listOf(stay(1, "TH", "2026-06-16"))
        val store = InMemoryLimitReminderStore()

        val first = scan(stays = stays, now = Instant.parse("2026-12-15T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.REACHED, first.single().stepKind)
        assertEquals(183, first.single().daysUsed)

        // 1 Jun 2027: 152 days in the 2027 tax year — warning again, even though the old marker
        // was the tighter reached step.
        val second = scan(stays = stays, now = Instant.parse("2027-06-01T12:00:00Z"), store = store)
        assertEquals(1, second.size)
        assertEquals(LimitReminderStepKind.WARNING, second.single().stepKind)
        assertEquals(152, second.single().daysUsed)
    }

    @Test
    fun `changing a warning lead resets only the affected limit`() = runTest {
        // Entry 24 Mar 2026 on 1 Sep: 162 tax days and 162 Schengen days.
        val stays = listOf(stay(1, "DE", "2026-03-24"))
        val store = InMemoryLimitReminderStore()
        val at = Instant.parse("2026-09-01T12:00:00Z")

        val initial = scan(stays = stays, now = at, store = store)
        assertEquals(
            setOf(LimitReminderKind.TAX_183, LimitReminderKind.SCHENGEN),
            initial.map { it.kind }.toSet(),
        )
        assertTrue(scan(stays = stays, now = at, store = store).isEmpty())

        val changed = scan(
            stays = stays,
            now = at,
            thresholds = StatusThresholds(taxWarningDays = 20),
            store = store,
        )
        assertEquals(listOf(LimitReminderKind.TAX_183), changed.map { it.kind })
        assertEquals(LimitReminderStepKind.WARNING, changed.single().stepKind)
        assertEquals(162, changed.single().daysUsed)
        assertTrue(
            scan(
                stays = stays,
                now = at,
                thresholds = StatusThresholds(taxWarningDays = 20),
                store = store,
            ).isEmpty(),
        )
    }

    @Test
    fun `changing a warning lead keeps a tighter step that already fired`() = runTest {
        val stays = listOf(stay(1, "TH", "2026-03-03"))
        val store = InMemoryLimitReminderStore()
        val at = Instant.parse("2026-09-01T12:00:00Z")

        val reached = scan(stays = stays, now = at, store = store)
        assertEquals(LimitReminderStepKind.REACHED, reached.single().stepKind)
        assertEquals(183, reached.single().daysUsed)

        val changed = scan(
            stays = stays,
            now = at,
            thresholds = StatusThresholds(taxWarningDays = 20),
            store = store,
        )
        assertTrue(changed.isEmpty(), "the tighter reached step must not replay or be swallowed by a lead change")
        assertEquals(20, store.marker(LimitReminderKeys.tax("TH"))?.warningLead)
    }

    @Test
    fun `retroactive edit adding days fires the newly crossed step`() = runTest {
        val store = InMemoryLimitReminderStore()
        assertTrue(scan(stays = listOf(stay(1, "TH", "2026-07-23")), store = store).isEmpty())

        val warning = scan(stays = listOf(stay(1, "TH", "2026-07-22")), store = store)
        assertEquals(LimitReminderStepKind.WARNING, warning.single().stepKind)

        val reached = scan(stays = listOf(stay(1, "TH", "2026-06-15")), store = store)
        assertEquals(1, reached.size, "a jump to 183 fires only the tightest step")
        assertEquals(LimitReminderStepKind.REACHED, reached.single().stepKind)
    }

    @Test
    fun `retroactive edit dropping below warning resets and a later edit fires again`() = runTest {
        val store = InMemoryLimitReminderStore()
        val warningStay = listOf(stay(1, "TH", "2026-07-22"))
        assertEquals(1, scan(stays = warningStay, store = store).size)

        val normalStay = listOf(stay(1, "TH", "2026-10-06")) // 70 days used
        assertTrue(scan(stays = normalStay, store = store).isEmpty())
        assertNull(store.marker(LimitReminderKeys.tax("TH")))

        val again = scan(stays = warningStay, store = store)
        assertEquals(LimitReminderStepKind.WARNING, again.single().stepKind)
    }

    @Test
    fun `retroactive edit from danger back to warning does not refire and danger fires again`() = runTest {
        val store = InMemoryLimitReminderStore()
        val dangerStay = listOf(stay(1, "DE", "2026-09-19")) // Schengen 87
        val warningStay = listOf(stay(1, "DE", "2026-09-28")) // Schengen 78

        val danger = scan(stays = dangerStay, store = store)
        assertEquals(LimitReminderKind.SCHENGEN, danger.single().kind)
        assertEquals(LimitReminderStepKind.DANGER, danger.single().stepKind)

        assertTrue(scan(stays = warningStay, store = store).isEmpty(), "moving back to warning does not refire")

        val dangerAgain = scan(stays = dangerStay, store = store)
        assertEquals(LimitReminderStepKind.DANGER, dangerAgain.single().stepKind)
    }

    @Test
    fun `stay permission period rolls with a new stay`() = runTest {
        val visas = listOf(
            visa(id = 3, country = "TH", type = VisaType.NO_VISA_REQUIRED, maxStayDays = 30),
        )
        val store = InMemoryLimitReminderStore()
        val first = scan(stays = listOf(stay(1, "TH", "2026-11-20")), visas = visas, store = store)
        assertEquals(LimitReminderStepKind.WARNING, first.single().stepKind)

        val second = scan(stays = listOf(stay(2, "TH", "2026-11-20")), visas = visas, store = store)
        assertEquals(LimitReminderStepKind.WARNING, second.single().stepKind, "a new stay is a new period")
    }

    @Test
    fun `Schengen is skipped for EU EEA and Swiss citizens`() = runTest {
        val documents = listOf(
            PersonalDocument(
                id = 1,
                type = PersonalDocumentType.PASSPORT,
                countryCode = "DE",
                documentNumber = null,
                fullName = null,
                nationality = "DE",
                issuedAt = null,
                validUntil = null,
                notes = null,
                createdAt = now,
            ),
        )
        val store = InMemoryLimitReminderStore()
        val reminders = scan(
            stays = listOf(stay(1, "DE", "2026-09-28")), // Schengen 78, tax 78
            documents = documents,
            store = store,
        )
        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `no current stay ends the episode and returning warns again`() = runTest {
        val store = InMemoryLimitReminderStore()
        val warningStay = listOf(stay(1, "TH", "2026-07-22"))
        assertEquals(1, scan(stays = warningStay, store = store).size)

        assertTrue(scan(stays = emptyList(), store = store).isEmpty())
        val again = scan(stays = warningStay, store = store)
        assertEquals(LimitReminderStepKind.WARNING, again.single().stepKind)
    }

    @Test
    fun `failed post leaves the marker unacknowledged so retry redelivers only the unsent reminder`() = runTest {
        // Entry 24 Mar 2026 on 1 Sep: both Schengen and 183-day warnings are due.
        val stays = listOf(stay(1, "DE", "2026-03-24"))
        val store = InMemoryLimitReminderStore()
        val at = Instant.parse("2026-09-01T12:00:00Z")

        val (useCase, first) = scanPending(stays = stays, now = at, store = store)
        assertEquals(
            setOf(LimitReminderKind.SCHENGEN, LimitReminderKind.TAX_183),
            first.map { it.reminder.kind }.toSet(),
        )
        assertNull(store.marker(first.first().limitKey), "nothing is consumed before a post succeeds")

        // First post succeeds; the second post throws and is never acknowledged.
        useCase.acknowledge(first.first())
        val (_, retry) = scanPending(stays = stays, now = at, store = store)
        assertEquals(listOf(first.last().reminder), retry.map { it.reminder })
        assertNull(store.marker(first.last().limitKey))
        assertEquals(first.first().marker, store.marker(first.first().limitKey))

        useCase.acknowledge(retry.single())
        assertTrue(scan(stays = stays, now = at, store = store).isEmpty())
    }

    @Test
    fun `seedMarkers records passed steps silently and the next step still fires`() = runTest {
        // Entry 28 Sep: 78 Schengen days on 14 Dec — warning step already passed.
        val stays = listOf(stay(1, "DE", "2026-09-28"))
        val store = InMemoryLimitReminderStore()
        val (useCase, _) = scanPending(stays = stays, now = now, store = store)

        useCase.seedMarkers()

        assertTrue(
            scan(stays = stays, now = now, store = store).isEmpty(),
            "a step already passed at restore time must be recorded as sent without notifying",
        )
        val next = scan(stays = stays, now = Instant.parse("2026-12-20T12:00:00Z"), store = store)
        assertEquals(LimitReminderStepKind.SEVEN_DAYS, next.single().stepKind)
    }

    private suspend fun scan(
        stays: List<CountryStay>,
        visas: List<Visa> = emptyList(),
        documents: List<PersonalDocument> = emptyList(),
        store: InMemoryLimitReminderStore = InMemoryLimitReminderStore(),
        now: Instant = this.now,
        thresholds: StatusThresholds = StatusThresholds.Default,
        taxYearStartMonth: Int = 1,
    ): List<LimitReminder> {
        val (useCase, pending) = scanPending(
            stays = stays,
            visas = visas,
            documents = documents,
            store = store,
            now = now,
            thresholds = thresholds,
            taxYearStartMonth = taxYearStartMonth,
        )
        pending.forEach { useCase.acknowledge(it) }
        return pending.map { it.reminder }
    }

    private suspend fun scanPending(
        stays: List<CountryStay>,
        visas: List<Visa> = emptyList(),
        documents: List<PersonalDocument> = emptyList(),
        store: InMemoryLimitReminderStore = InMemoryLimitReminderStore(),
        now: Instant = this.now,
        thresholds: StatusThresholds = StatusThresholds.Default,
        taxYearStartMonth: Int = 1,
    ): Pair<ScanForLimitRemindersUseCase, List<PendingLimitReminder>> {
        val clock = object : Clock {
            override fun now(): Instant = now
        }
        val useCase = ScanForLimitRemindersUseCase(
            stayRepository = StubCountryStayRepository(stays),
            visaRepository = StubVisaRepository(visas),
            observeCitizenships = ObserveCitizenships(StubPersonalDocumentRepository(documents), clock),
            store = store,
            config = { LimitReminderConfig(taxYearStartMonth, thresholds) },
            clock = clock,
            timeZone = { TimeZone.UTC },
        )
        return useCase to useCase()
    }

    private fun stay(id: Long, country: String, entry: String, exit: String? = null): CountryStay =
        CountryStay(
            id = id,
            countryCode = country,
            entryAt = Instant.parse("${entry}T12:00:00Z"),
            exitAt = exit?.let { Instant.parse("${it}T12:00:00Z") },
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.LOW,
            notes = null,
            source = StaySource.MANUAL,
        )

    private fun visa(
        id: Long,
        country: String,
        type: VisaType,
        maxStayDays: Int,
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = Instant.parse("2026-01-01T00:00:00Z"),
        validUntil = Instant.parse("2027-12-31T00:00:00Z"),
        maxStayDays = maxStayDays,
        multiEntry = true,
        notes = null,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    private class InMemoryLimitReminderStore : LimitReminderStore {
        private val markers = mutableMapOf<String, LimitReminderMarker>()

        override suspend fun marker(limitKey: String): LimitReminderMarker? = markers[limitKey]

        override suspend fun setMarker(limitKey: String, marker: LimitReminderMarker) {
            markers[limitKey] = marker
        }

        override suspend fun clearForLimit(limitKey: String) {
            markers.remove(limitKey)
        }

        override suspend fun clearAll() {
            markers.clear()
        }
    }

    private class StubCountryStayRepository(private val stays: List<CountryStay>) : CountryStayRepository {
        override fun observeAll(): Flow<List<CountryStay>> = flowOf(stays)
        override fun observeCurrent(): Flow<CountryStay?> = flowOf(stays.firstOrNull { it.exitAt == null })
        override suspend fun getAll(): List<CountryStay> = stays
        override suspend fun getCurrent(): CountryStay? = stays.firstOrNull { it.exitAt == null }
        override suspend fun getById(id: Long): CountryStay? = stays.firstOrNull { it.id == id }
        override suspend fun count(): Long = stays.size.toLong()
        override suspend fun deleteAll() = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun insertOpenStay(
            countryCode: String,
            entryAt: Instant,
            entryLat: Double?,
            entryLng: Double?,
            confidence: StayConfidence,
            source: StaySource,
            notes: String?,
        ): Long = error("unused")
        override suspend fun insertClosedStay(
            countryCode: String,
            entryAt: Instant,
            exitAt: Instant,
            entryLat: Double?,
            entryLng: Double?,
            exitLat: Double?,
            exitLng: Double?,
            confidence: StayConfidence,
            source: StaySource,
            notes: String?,
        ): Long = error("unused")
        override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) =
            error("unused")
        override suspend fun updateStay(
            id: Long,
            countryCode: String,
            entryAt: Instant,
            exitAt: Instant?,
            confidence: StayConfidence,
            notes: String?,
        ) = error("unused")
        override suspend fun splitStay(id: Long, atInstant: Instant): Long = error("unused")
        override suspend fun mergeStays(firstId: Long, secondId: Long): Long = error("unused")
    }

    private class StubVisaRepository(private val all: List<Visa>) : VisaRepository {
        override fun observeAll(): Flow<List<Visa>> = flowOf(all)
        override suspend fun getAll(): List<Visa> = all
        override suspend fun getById(id: Long): Visa? = all.firstOrNull { it.id == id }
        override suspend fun getByCountry(countryCode: String): List<Visa> = all.filter { it.countryCode == countryCode }
        override suspend fun getActiveAt(instant: Instant): List<Visa> =
            all.filter { it.validFrom <= instant && it.validUntil >= instant }
        override suspend fun insert(
            countryCode: String,
            type: VisaType,
            scope: VisaScope,
            documentNumber: String?,
            issuedAt: Instant?,
            validFrom: Instant,
            validUntil: Instant,
            maxStayDays: Int?,
            multiEntry: Boolean,
            notes: String?,
            createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long,
            countryCode: String,
            type: VisaType,
            scope: VisaScope,
            documentNumber: String?,
            issuedAt: Instant?,
            validFrom: Instant,
            validUntil: Instant,
            maxStayDays: Int?,
            multiEntry: Boolean,
            notes: String?,
        ) = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun deleteAll() = error("unused")
        override suspend fun count(): Long = all.size.toLong()
    }

    private class StubPersonalDocumentRepository(
        private val all: List<PersonalDocument>,
    ) : PersonalDocumentRepository {
        override fun observeAll(): Flow<List<PersonalDocument>> = flowOf(all)
        override suspend fun getAll(): List<PersonalDocument> = all
        override suspend fun getById(id: Long): PersonalDocument? = all.firstOrNull { it.id == id }
        override suspend fun getByType(type: PersonalDocumentType): List<PersonalDocument> =
            all.filter { it.type == type }
        override suspend fun insert(
            type: PersonalDocumentType,
            countryCode: String,
            documentNumber: String?,
            fullName: String?,
            nationality: String?,
            issuedAt: Instant?,
            validUntil: Instant?,
            notes: String?,
            createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long,
            type: PersonalDocumentType,
            countryCode: String,
            documentNumber: String?,
            fullName: String?,
            nationality: String?,
            issuedAt: Instant?,
            validUntil: Instant?,
            notes: String?,
        ) = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun deleteAll() = error("unused")
        override suspend fun count(): Long = all.size.toLong()
    }
}
