package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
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

class ScanForExpiryRemindersUseCaseTest {

    @Test
    fun visaFarFromExpiryProducesNoReminder() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 60, now = now))
        val (scan, store) = harness(visas, now)
        val reminders = scan()
        assertTrue(reminders.isEmpty(), "60 days out is outside all buckets")
        assertEquals(null, store.lastFiredBucket(1))
    }

    @Test
    fun firstScanInside30DayBucketFires30() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 25, now = now))
        val (scan, store) = harness(visas, now)
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals(25, reminders[0].daysUntilExpiry)
        assertEquals(30, store.lastFiredBucket(1))
    }

    @Test
    fun secondScanSameBucketDoesNotRefire() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 25, now = now))
        val (scan, _) = harness(visas, now)
        scan()
        val second = scan()
        assertTrue(second.isEmpty())
    }

    @Test
    fun crossingFromSparseIntoTighterBucketFiresAgain() = runTest {
        val now1 = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 25, now = now1))
        val store = InMemoryReminderStore()
        ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now1),
            timeZone = { TimeZone.UTC },
        )()
        // Time passes — now 6 days remain (inside 7-day bucket).
        val now2 = now1 + 19.days
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now2),
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(1, reminders.size)
        assertEquals(6, reminders[0].daysUntilExpiry)
        assertEquals(7, store.lastFiredBucket(1))
    }

    @Test
    fun firstScanInsideTightBucketSkipsLargerOnes() = runTest {
        // User installed app with a visa that already has 5 days left — fire 7-bucket,
        // do NOT also fire 30-bucket (we'd be telling the user about expiry twice).
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 5, now = now))
        val (scan, store) = harness(visas, now)
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals(5, reminders[0].daysUntilExpiry)
        assertEquals(7, store.lastFiredBucket(1))
    }

    @Test
    fun expiredVisaDoesNotFire() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = -5, now = now))
        val (scan, _) = harness(visas, now)
        assertTrue(scan().isEmpty())
    }

    @Test
    fun multipleVisasEachInDifferentBuckets() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(
            visa(id = 1, validUntilDaysFromNow = 25, now = now),
            visa(id = 2, validUntilDaysFromNow = 3, now = now),
            visa(id = 3, validUntilDaysFromNow = 60, now = now),
        )
        val (scan, store) = harness(visas, now)
        val reminders = scan()
        assertEquals(2, reminders.size)
        assertEquals(30, store.lastFiredBucket(1))
        assertEquals(7, store.lastFiredBucket(2))
        assertEquals(null, store.lastFiredBucket(3))
    }

    @Test
    fun clearForVisaAllowsRefireOnRescan() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 25, now = now))
        val (scan, store) = harness(visas, now)
        scan()
        store.clearForVisa(1)
        val again = scan()
        assertEquals(1, again.size)
    }

    private fun harness(
        visas: List<Visa>,
        now: Instant,
    ): Pair<ScanForExpiryRemindersUseCase, InMemoryReminderStore> {
        val store = InMemoryReminderStore()
        val scan = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
        )
        return scan to store
    }

    /**
     * Regression: validUntil is stored as midnight-UTC (date picker convention). On a
     * mid-day "now", the old `(validUntil - now).inWholeDays` truncated to a 24h-block
     * count and reported one day too few — firing the 1-day notification two days early.
     */
    @Test
    fun midDayNowDoesNotUnderCountCalendarDaysRemaining() = runTest {
        // now: 2026-06-18 14:00 UTC. validUntil: 2026-06-20 00:00 UTC (= the calendar
        // date "2026-06-20"). Calendar diff is 2 days; the legacy duration math gave 1.
        val now = Instant.parse("2026-06-18T14:00:00Z")
        val validUntil = Instant.parse("2026-06-20T00:00:00Z")
        val visas = listOf(
            visa(id = 1, validUntilDaysFromNow = 0, now = now).copy(validUntil = validUntil),
        )
        val store = InMemoryReminderStore()
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(1, reminders.size)
        assertEquals(2, reminders[0].daysUntilExpiry)
        // 2 days left → 7-day bucket fires (not the 1-day bucket).
        assertEquals(7, store.lastFiredBucket(1))
    }

    private fun visa(id: Long, validUntilDaysFromNow: Int, now: Instant): Visa = Visa(
        id = id,
        countryCode = "DE",
        type = VisaType.TOURIST,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = now - 30.days,
        validUntil = now + validUntilDaysFromNow.days,
        maxStayDays = null,
        multiEntry = true,
        notes = null,
        createdAt = now - 30.days,
    )

    private fun fixedClock(now: Instant): Clock = object : Clock {
        override fun now(): Instant = now
    }

    private class StubVisaRepository(private val all: List<Visa>) : VisaRepository {
        override fun observeAll(): Flow<List<Visa>> = flowOf(all)
        override suspend fun getAll(): List<Visa> = all
        override suspend fun getById(id: Long): Visa? = all.firstOrNull { it.id == id }
        override suspend fun getByCountry(countryCode: String): List<Visa> =
            all.filter { it.countryCode == countryCode }
        override suspend fun getActiveAt(instant: Instant): List<Visa> =
            all.filter { it.validFrom <= instant && it.validUntil >= instant }

        @Suppress("LongParameterList")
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
        ): Long = error("not used in this test")

        @Suppress("LongParameterList")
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
        ) = error("not used in this test")

        override suspend fun deleteById(id: Long) = error("not used in this test")
        override suspend fun deleteAll() = error("not used in this test")
        override suspend fun count(): Long = all.size.toLong()
    }

    private class InMemoryReminderStore : VisaReminderStore {
        private val map = mutableMapOf<Long, Int>()
        override suspend fun lastFiredBucket(visaId: Long): Int? = map[visaId]
        override suspend fun setLastFiredBucket(visaId: Long, bucket: Int) {
            map[visaId] = bucket
        }
        override suspend fun clearForVisa(visaId: Long) {
            map.remove(visaId)
        }
        override suspend fun clearAll() {
            map.clear()
        }
    }
}
