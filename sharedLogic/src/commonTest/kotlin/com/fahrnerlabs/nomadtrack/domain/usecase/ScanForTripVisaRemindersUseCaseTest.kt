package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class ScanForTripVisaRemindersUseCaseTest {

    private val today = LocalDate(2026, 1, 1)
    private val now = today.atStartOfDayIn(TimeZone.UTC)

    private fun trip(id: Long, country: String, startDaysOut: Int, lengthDays: Int = 10): PlannedTrip {
        val start = LocalDate.fromEpochDays(today.toEpochDays() + startDaysOut)
        return PlannedTrip(
            id = id,
            countryCode = country,
            startDate = start,
            endDate = LocalDate.fromEpochDays(start.toEpochDays() + lengthDays),
            status = PlannedTripStatus.BOOKED,
            notes = null,
            createdAt = now,
        )
    }

    @Test
    fun tripFarOutProducesNoReminder() = runTest {
        val (scan, store) = harness(listOf(trip(1, "VN", startDaysOut = 90)))
        assertTrue(scan().isEmpty(), "90 days out is outside all lead buckets")
        assertEquals(null, store.lastFiredBucket(1))
    }

    @Test
    fun tripInside60DayBucketFires60() = runTest {
        val (scan, store) = harness(listOf(trip(1, "VN", startDaysOut = 50)))
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals("VN", reminders[0].countryCode)
        assertEquals(50, reminders[0].daysUntilStart)
        assertEquals(60, store.lastFiredBucket(1))
    }

    @Test
    fun secondScanSameBucketDoesNotRefire() = runTest {
        val (scan, _) = harness(listOf(trip(1, "VN", startDaysOut = 50)))
        scan()
        assertTrue(scan().isEmpty())
    }

    @Test
    fun tripAlreadyUnderWayDoesNotFire() = runTest {
        val (scan, _) = harness(listOf(trip(1, "VN", startDaysOut = -2)))
        assertTrue(scan().isEmpty())
    }

    @Test
    fun coveringVisaSuppressesTheReminder() = runTest {
        val visa = Visa(
            id = 1, countryCode = "VN", type = VisaType.TOURIST, scope = VisaScope.SINGLE,
            documentNumber = null, issuedAt = null,
            validFrom = now,
            validUntil = LocalDate(2026, 12, 31).atStartOfDayIn(TimeZone.UTC),
            maxStayDays = null, multiEntry = true, notes = null, createdAt = now,
        )
        val (scan, _) = harness(listOf(trip(1, "VN", startDaysOut = 50)), visas = listOf(visa))
        assertTrue(scan().isEmpty(), "a visa that spans the trip suppresses the reminder")
    }

    @Test
    fun visaExpiringBeforeTheTripStillReminds() = runTest {
        val visa = Visa(
            id = 1, countryCode = "VN", type = VisaType.TOURIST, scope = VisaScope.SINGLE,
            documentNumber = null, issuedAt = null,
            validFrom = now,
            validUntil = LocalDate(2026, 1, 20).atStartOfDayIn(TimeZone.UTC),
            maxStayDays = null, multiEntry = true, notes = null, createdAt = now,
        )
        // Trip starts 50 days out; the visa on file expired before the trip.
        val (scan, _) = harness(listOf(trip(1, "VN", startDaysOut = 50)), visas = listOf(visa))
        assertEquals(1, scan().size, "a visa expiring before the trip still needs a reminder")
    }

    @Test
    fun exemptCitizenGetsNoSchengenTripReminder() = runTest {
        // A German planning France needs no visa → no reminder.
        val germanPassport = PersonalDocument(
            id = 1, type = PersonalDocumentType.PASSPORT, countryCode = "DE",
            documentNumber = null, fullName = null, nationality = "DE",
            issuedAt = null, validUntil = null, notes = null, createdAt = now,
        )
        val (scan, _) = harness(
            trips = listOf(trip(1, "FR", startDaysOut = 40)),
            documents = listOf(germanPassport),
        )
        assertTrue(scan().isEmpty())
    }

    @Test
    fun clearForTripAllowsRefire() = runTest {
        val (scan, store) = harness(listOf(trip(1, "VN", startDaysOut = 50)))
        scan()
        store.clearForTrip(1)
        assertEquals(1, scan().size)
    }

    @Test
    fun seedMarkersRecordsTheCurrentBucketSilentlyAndATighterBucketStillFires() = runTest {
        val trip = trip(1, "VN", startDaysOut = 50)
        val store = InMemoryStore()
        ScanForTripVisaRemindersUseCase(
            plannedTripRepository = StubPlannedTripRepository(listOf(trip)),
            visaRepository = StubVisaRepository(emptyList()),
            observeCitizenships = ObserveCitizenships(
                StubPersonalDocumentRepository(emptyList()),
                object : Clock { override fun now(): Instant = now },
            ),
            store = store,
            clock = object : Clock { override fun now(): Instant = now },
            timeZone = { TimeZone.UTC },
        ).seedMarkers()
        assertEquals(60, store.lastFiredBucket(1))
        assertTrue(
            ScanForTripVisaRemindersUseCase(
                plannedTripRepository = StubPlannedTripRepository(listOf(trip)),
                visaRepository = StubVisaRepository(emptyList()),
                observeCitizenships = ObserveCitizenships(
                    StubPersonalDocumentRepository(emptyList()),
                    object : Clock { override fun now(): Instant = now },
                ),
                store = store,
                clock = object : Clock { override fun now(): Instant = now },
                timeZone = { TimeZone.UTC },
            )().isEmpty(),
            "the already-passed bucket must not notify after restore",
        )

        val later = trip.copy(startDate = LocalDate.fromEpochDays(today.toEpochDays() + 10),
            endDate = LocalDate.fromEpochDays(today.toEpochDays() + 20))
        val next = ScanForTripVisaRemindersUseCase(
            plannedTripRepository = StubPlannedTripRepository(listOf(later)),
            visaRepository = StubVisaRepository(emptyList()),
            observeCitizenships = ObserveCitizenships(
                StubPersonalDocumentRepository(emptyList()),
                object : Clock { override fun now(): Instant = now },
            ),
            store = store,
            clock = object : Clock { override fun now(): Instant = now },
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(14, store.lastFiredBucket(1))
        assertEquals(10, next.single().daysUntilStart)
    }

    private fun harness(
        trips: List<PlannedTrip>,
        visas: List<Visa> = emptyList(),
        documents: List<PersonalDocument> = emptyList(),
    ): Pair<ScanForTripVisaRemindersUseCase, InMemoryStore> {
        val store = InMemoryStore()
        val scan = ScanForTripVisaRemindersUseCase(
            plannedTripRepository = StubPlannedTripRepository(trips),
            visaRepository = StubVisaRepository(visas),
            observeCitizenships = ObserveCitizenships(
                StubPersonalDocumentRepository(documents),
                object : Clock { override fun now(): Instant = now },
            ),
            store = store,
            clock = object : Clock { override fun now(): Instant = now },
            timeZone = { TimeZone.UTC },
        )
        return scan to store
    }

    private class InMemoryStore : TripVisaReminderStore {
        private val map = mutableMapOf<Long, Int>()
        override suspend fun lastFiredBucket(tripId: Long): Int? = map[tripId]
        override suspend fun setLastFiredBucket(tripId: Long, bucket: Int) { map[tripId] = bucket }
        override suspend fun clearForTrip(tripId: Long) { map.remove(tripId) }
        override suspend fun clearAll() { map.clear() }
    }

    private class StubPlannedTripRepository(private val all: List<PlannedTrip>) : PlannedTripRepository {
        override fun observeAll(): Flow<List<PlannedTrip>> = flowOf(all)
        override suspend fun getAll(): List<PlannedTrip> = all
        override suspend fun getById(id: Long): PlannedTrip? = all.firstOrNull { it.id == id }
        override suspend fun insert(
            countryCode: String,
            startDate: LocalDate,
            endDate: LocalDate,
            status: PlannedTripStatus,
            notes: String?,
            createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long,
            countryCode: String,
            startDate: LocalDate,
            endDate: LocalDate,
            status: PlannedTripStatus,
            notes: String?,
        ) = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun deleteAll() = error("unused")
        override suspend fun count(): Long = all.size.toLong()
        override fun observeEvidence(tripId: Long): Flow<List<PlannedTripEvidence>> = flowOf(emptyList())
        override suspend fun getAllEvidence(): List<PlannedTripEvidence> = emptyList()
        override suspend fun getEvidenceById(id: Long): PlannedTripEvidence? = null
        override suspend fun insertEvidence(
            tripId: Long,
            type: EvidenceType,
            filePath: String,
            createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun deleteEvidenceById(id: Long) = error("unused")
        override suspend fun deleteAllEvidence() = error("unused")
    }

    private class StubVisaRepository(private val all: List<Visa>) : VisaRepository {
        override fun observeAll(): Flow<List<Visa>> = flowOf(all)
        override suspend fun getAll(): List<Visa> = all
        override suspend fun getById(id: Long): Visa? = all.firstOrNull { it.id == id }
        override suspend fun getByCountry(countryCode: String): List<Visa> =
            all.filter { it.countryCode == countryCode }
        override suspend fun getActiveAt(instant: Instant): List<Visa> = all
        override suspend fun insert(
            countryCode: String, type: VisaType, scope: VisaScope, documentNumber: String?,
            issuedAt: Instant?, validFrom: Instant, validUntil: Instant, maxStayDays: Int?,
            multiEntry: Boolean, notes: String?, createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long, countryCode: String, type: VisaType, scope: VisaScope, documentNumber: String?,
            issuedAt: Instant?, validFrom: Instant, validUntil: Instant, maxStayDays: Int?,
            multiEntry: Boolean, notes: String?,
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
            type: PersonalDocumentType, countryCode: String, documentNumber: String?,
            fullName: String?, nationality: String?, issuedAt: Instant?, validUntil: Instant?,
            notes: String?, createdAt: Instant?,
        ): Long = error("unused")
        override suspend fun update(
            id: Long, type: PersonalDocumentType, countryCode: String, documentNumber: String?,
            fullName: String?, nationality: String?, issuedAt: Instant?, validUntil: Instant?,
            notes: String?,
        ) = error("unused")
        override suspend fun deleteById(id: Long) = error("unused")
        override suspend fun deleteAll() = error("unused")
        override suspend fun count(): Long = all.size.toLong()
    }
}
