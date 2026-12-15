package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class ScanForDocumentExpiryRemindersUseCaseTest {

    @Test
    fun farFromExpiryProducesNoReminder() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val docs = listOf(doc(id = 1, validUntilDaysFromNow = 400, now = now))
        val (scan, store) = harness(docs, now)
        val reminders = scan()
        assertTrue(reminders.isEmpty(), "400 days out is outside all document buckets")
        assertEquals(null, store.lastFiredBucket(1))
    }

    @Test
    fun firstScanInside180DayBucketFires180() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val docs = listOf(doc(id = 1, validUntilDaysFromNow = 150, now = now))
        val (scan, store) = harness(docs, now)
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals(150, reminders[0].daysUntilExpiry)
        assertEquals(180, store.lastFiredBucket(1))
    }

    @Test
    fun firstScanInsideTighterBucketSkipsLargerOnes() = runTest {
        // First time we see a doc with 40 days left → fire 90-bucket, don't replay 180.
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val docs = listOf(doc(id = 1, validUntilDaysFromNow = 40, now = now))
        val (scan, store) = harness(docs, now)
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals(40, reminders[0].daysUntilExpiry)
        assertEquals(90, store.lastFiredBucket(1))
    }

    @Test
    fun documentWithoutExpiryDoesNotFire() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val docs = listOf(doc(id = 1, validUntilDaysFromNow = null, now = now))
        val (scan, _) = harness(docs, now)
        assertTrue(scan().isEmpty())
    }

    @Test
    fun crossingFromSparseIntoTighterBucketFiresAgain() = runTest {
        val start = Instant.parse("2026-06-18T00:00:00Z")
        val docs = listOf(doc(id = 1, validUntilDaysFromNow = 150, now = start))
        val store = InMemoryStore()
        ScanForDocumentExpiryRemindersUseCase(
            documentRepository = StubRepo(docs),
            store = store,
            clock = fixedClock(start),
            timeZone = { TimeZone.UTC },
        )()
        // 90 days later — we're inside the 60-day-remaining → 90-bucket window.
        val later = start + 90.days
        val reminders = ScanForDocumentExpiryRemindersUseCase(
            documentRepository = StubRepo(docs),
            store = store,
            clock = fixedClock(later),
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(1, reminders.size)
        assertEquals(60, reminders[0].daysUntilExpiry)
        assertEquals(90, store.lastFiredBucket(1))
    }

    @Test
    fun legacyDocumentMarkersKeepThe180_90_30_0StepsWithoutRefiring() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val cases = listOf(
            0 to 0,
            30 to 30,
            90 to 90,
            180 to 180,
            30 to 20,
        )
        cases.forEach { (lastFired, daysLeft) ->
            val store = InMemoryStore()
            store.setLastFiredBucket(1, lastFired)
            val reminders = ScanForDocumentExpiryRemindersUseCase(
                documentRepository = StubRepo(listOf(doc(1, daysLeft, now))),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
            )()
            assertTrue(reminders.isEmpty(), "lastFired=$lastFired daysLeft=$daysLeft")
            assertEquals(lastFired, store.lastFiredBucket(1))
        }
    }

    @Test
    fun seedMarkersRecordsTheCurrentBucketSilentlyAndATighterBucketStillFires() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val doc = doc(id = 1, validUntilDaysFromNow = 150, now = now)
        val store = InMemoryStore()
        ScanForDocumentExpiryRemindersUseCase(
            documentRepository = StubRepo(listOf(doc)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
        ).seedMarkers()
        assertEquals(180, store.lastFiredBucket(1))
        assertTrue(
            ScanForDocumentExpiryRemindersUseCase(
                documentRepository = StubRepo(listOf(doc)),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
            )().isEmpty(),
            "the already-passed bucket must not notify after restore",
        )

        val later = now + 90.days
        val next = ScanForDocumentExpiryRemindersUseCase(
            documentRepository = StubRepo(listOf(doc)),
            store = store,
            clock = fixedClock(later),
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(90, store.lastFiredBucket(1))
        assertEquals(60, next.single().daysUntilExpiry)
    }

    private fun harness(
        docs: List<PersonalDocument>,
        now: Instant,
    ): Pair<ScanForDocumentExpiryRemindersUseCase, InMemoryStore> {
        val store = InMemoryStore()
        val scan = ScanForDocumentExpiryRemindersUseCase(
            documentRepository = StubRepo(docs),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
        )
        return scan to store
    }

    private fun doc(id: Long, validUntilDaysFromNow: Int?, now: Instant): PersonalDocument =
        PersonalDocument(
            id = id,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = validUntilDaysFromNow?.let { now + it.days },
            notes = null,
            createdAt = now - 30.days,
        )

    private fun fixedClock(now: Instant): Clock = object : Clock {
        override fun now(): Instant = now
    }

    private class StubRepo(private val all: List<PersonalDocument>) : PersonalDocumentRepository {
        override fun observeAll(): Flow<List<PersonalDocument>> = flowOf(all)
        override suspend fun getAll(): List<PersonalDocument> = all
        override suspend fun getById(id: Long): PersonalDocument? =
            all.firstOrNull { it.id == id }
        override suspend fun getByType(type: PersonalDocumentType): List<PersonalDocument> =
            all.filter { it.type == type }

        @Suppress("LongParameterList")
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
        ): Long = error("not used")

        @Suppress("LongParameterList")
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
        ) = error("not used")

        override suspend fun deleteById(id: Long) = error("not used")
        override suspend fun deleteAll() = error("not used")
        override suspend fun count(): Long = all.size.toLong()
    }

    private class InMemoryStore : DocumentReminderStore {
        private val map = mutableMapOf<Long, Int>()
        override suspend fun lastFiredBucket(documentId: Long): Int? = map[documentId]
        override suspend fun setLastFiredBucket(documentId: Long, bucket: Int) {
            map[documentId] = bucket
        }
        override suspend fun clearForDocument(documentId: Long) {
            map.remove(documentId)
        }
        override suspend fun clearAll() {
            map.clear()
        }
    }
}
