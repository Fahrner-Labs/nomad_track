package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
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
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 100, now = now))
        val (scan, store) = harness(visas, now)
        val reminders = scan()
        assertTrue(reminders.isEmpty(), "100 days out is outside all buckets")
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
    fun expiredVisaAwayFromHereIsQuietAndDoesNotFire() = runTest {
        val now = Instant.parse("2026-06-18T12:00:00Z")
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = -1, now = now, country = "TH"))
        val store = InMemoryReminderStore()
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            context = ExpiredDocumentContextLoaders(openStayCountry = { "DE" }),
        )()
        assertTrue(reminders.isEmpty())
        assertEquals(null, store.lastFiredBucket(1))
    }

    @Test
    fun expiredVisaWhereTheUserIsNowStillFires() = runTest {
        val now = Instant.parse("2026-06-18T12:00:00Z")
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = -1, now = now, country = "TH"))
        val store = InMemoryReminderStore()
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            context = ExpiredDocumentContextLoaders(openStayCountry = { "TH" }),
        )()
        assertEquals(1, reminders.size)
        assertEquals(0, store.lastFiredBucket(1))
    }

    @Test
    fun expiredVisaWithAPlannedTripToTheCountryStillFires() = runTest {
        val now = Instant.parse("2026-06-18T12:00:00Z")
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = -1, now = now, country = "TH"))
        val trip = PlannedTrip(
            id = 1,
            countryCode = "TH",
            startDate = kotlinx.datetime.LocalDate(2026, 7, 1),
            endDate = kotlinx.datetime.LocalDate(2026, 7, 10),
            status = PlannedTripStatus.TENTATIVE,
            notes = null,
            createdAt = now,
        )
        val store = InMemoryReminderStore()
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            context = ExpiredDocumentContextLoaders(
                openStayCountry = { "DE" },
                plannedTrips = { listOf(trip) },
            ),
        )()
        assertEquals(1, reminders.size)
    }

    @Test
    fun expiredVisaSupersededByANewerValidVisaDoesNotFire() = runTest {
        val now = Instant.parse("2026-06-18T12:00:00Z")
        val visas = listOf(
            visa(id = 1, validUntilDaysFromNow = -1, now = now, country = "TH"),
            visa(id = 2, validUntilDaysFromNow = 300, now = now, country = "TH"),
        )
        val store = InMemoryReminderStore()
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(visas),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            context = ExpiredDocumentContextLoaders(openStayCountry = { "TH" }),
        )()
        assertTrue(reminders.none { it.visaId == 1L })
    }

    @Test
    fun multipleVisasEachInDifferentBuckets() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(
            visa(id = 1, validUntilDaysFromNow = 25, now = now),
            visa(id = 2, validUntilDaysFromNow = 3, now = now),
            visa(id = 3, validUntilDaysFromNow = 100, now = now),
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

    @Test
    fun residencePermitVisaUsesWarningDangerSevenAndDaySteps() = runTest {
        val start = Instant.parse("2026-06-18T00:00:00Z")
        val visa = visa(id = 1, validUntilDaysFromNow = 80, now = start, type = VisaType.RESIDENCE)
        val store = InMemoryReminderStore()
        suspend fun scanAt(daysLater: Int): List<ExpiryReminder> = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(start + daysLater.days),
            timeZone = { TimeZone.UTC },
        )()

        val warning = scanAt(0)
        assertEquals(1, warning.size)
        assertEquals(80, warning[0].daysUntilExpiry)
        assertEquals(90, store.lastFiredBucket(1))
        assertEquals(90, store.lastFiredWarningLead(1))
        assertTrue(scanAt(0).isEmpty())

        val stillWarning = scanAt(30)
        assertTrue(stillWarning.isEmpty(), "50 days left is still inside the warning point")

        val danger = scanAt(35)
        assertEquals(1, danger.size)
        assertEquals(45, danger[0].daysUntilExpiry)
        assertEquals(45, store.lastFiredBucket(1))

        assertTrue(scanAt(36).isEmpty())
        val seven = scanAt(73)
        assertEquals(1, seven.size)
        assertEquals(7, seven[0].daysUntilExpiry)
        assertEquals(7, store.lastFiredBucket(1))

        val day = scanAt(80)
        assertEquals(1, day.size)
        assertEquals(0, day[0].daysUntilExpiry)
        assertEquals(0, store.lastFiredBucket(1))
    }

    @Test
    fun stayPermissionVisaUsesPermitExpirySteps() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visa = visa(
            id = 1,
            validUntilDaysFromNow = 80,
            now = now,
            type = VisaType.TOURIST,
            maxStayDays = 30,
        )
        val (scan, store) = harness(listOf(visa), now)
        val reminders = scan()
        assertEquals(1, reminders.size)
        assertEquals(90, store.lastFiredBucket(1))
    }

    @Test
    fun warningLeadIncreaseResetsLastStepSentAndFiresTheNewWarningPoint() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(visa(id = 1, validUntilDaysFromNow = 60, now = now, type = VisaType.RESIDENCE))
        val store = InMemoryReminderStore()
        suspend fun scanWith(thresholds: StatusThresholds): List<ExpiryReminder> =
            ScanForExpiryRemindersUseCase(
                visaRepository = StubVisaRepository(visas),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
                thresholds = { thresholds },
            )()

        assertEquals(1, scanWith(StatusThresholds.Default).size)
        assertEquals(90, store.lastFiredBucket(1))
        assertEquals(90, store.lastFiredWarningLead(1))

        val changed = scanWith(StatusThresholds(residencePermitWarningDays = 120))
        assertEquals(1, changed.size, "the new 120-day warning point must not be swallowed")
        assertEquals(120, store.lastFiredBucket(1))
        assertEquals(120, store.lastFiredWarningLead(1))
        assertTrue(scanWith(StatusThresholds(residencePermitWarningDays = 120)).isEmpty())
    }

    @Test
    fun warningLeadChangeResetsOnlyAffectedItems() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visas = listOf(
            visa(id = 1, validUntilDaysFromNow = 60, now = now, type = VisaType.RESIDENCE),
            visa(id = 2, validUntilDaysFromNow = 60, now = now, type = VisaType.TOURIST),
        )
        val store = InMemoryReminderStore()
        suspend fun scanWith(thresholds: StatusThresholds): List<ExpiryReminder> =
            ScanForExpiryRemindersUseCase(
                visaRepository = StubVisaRepository(visas),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
                thresholds = { thresholds },
            )()

        assertEquals(2, scanWith(StatusThresholds.Default).size)
        val changed = scanWith(StatusThresholds(residencePermitWarningDays = 120))
        assertEquals(listOf(1L), changed.map { it.visaId })
        assertEquals(120, store.lastFiredBucket(1))
        assertEquals(90, store.lastFiredBucket(2))
    }

    @Test
    fun legacyMarkerMapsOntoNewStepsWithoutDuplicates() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        data class Case(
            val oldBucket: Int,
            val daysLeft: Int,
            val expectedFiredBucket: Int?,
        )

        val cases = listOf(
            // old 0/1/7/30 markers already covered the tighter new point.
            Case(oldBucket = 0, daysLeft = 0, expectedFiredBucket = null),
            Case(oldBucket = 1, daysLeft = 1, expectedFiredBucket = null),
            Case(oldBucket = 7, daysLeft = 7, expectedFiredBucket = null),
            Case(oldBucket = 30, daysLeft = 20, expectedFiredBucket = null),
            // The next new step below the legacy marker still fires.
            Case(oldBucket = 30, daysLeft = 6, expectedFiredBucket = 7),
            Case(oldBucket = 7, daysLeft = 0, expectedFiredBucket = 0),
        )

        cases.forEach { case ->
            val visa = visa(id = 1, validUntilDaysFromNow = case.daysLeft, now = now)
            val store = InMemoryReminderStore()
            store.setLastFiredBucket(1, case.oldBucket)
            val reminders = ScanForExpiryRemindersUseCase(
                visaRepository = StubVisaRepository(listOf(visa)),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
            )()
            if (case.expectedFiredBucket == null) {
                assertTrue(reminders.isEmpty(), "$case")
                assertEquals(case.oldBucket, store.lastFiredBucket(1), "$case")
            } else {
                assertEquals(1, reminders.size, "$case")
                assertEquals(case.expectedFiredBucket, store.lastFiredBucket(1), "$case")
            }
        }
    }

    @Test
    fun legacyMarkerResetsWhenTheWarningLeadIsAlreadyCustom() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val visa = visa(id = 1, validUntilDaysFromNow = 80, now = now, type = VisaType.RESIDENCE)
        val store = InMemoryReminderStore()
        store.setLastFiredBucket(1, 90)
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            thresholds = { StatusThresholds(residencePermitWarningDays = 120) },
        )()
        assertEquals(1, reminders.size, "a custom lead means the old marker cannot be trusted")
        assertEquals(120, store.lastFiredBucket(1))
    }

    @Test
    fun warningLeadChangeKeepsATighterSevenDayMarkerWithoutReplayingIt() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val visa = visa(id = 1, validUntilDaysFromNow = 5, now = now, type = VisaType.RESIDENCE)
        val store = InMemoryReminderStore()
        store.setLastFiredBucket(1, 7)
        store.setLastFiredWarningLead(1, 90)
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            thresholds = { StatusThresholds(residencePermitWarningDays = 120) },
        )()
        assertTrue(reminders.isEmpty(), "the 7-day step already fired and must not replay")
        assertEquals(7, store.lastFiredBucket(1))
        assertEquals(120, store.lastFiredWarningLead(1))
    }

    @Test
    fun warningLeadChangeKeepsATighterDangerMarkerWithoutReplayingIt() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val visa = visa(id = 1, validUntilDaysFromNow = 40, now = now, type = VisaType.RESIDENCE)
        val store = InMemoryReminderStore()
        store.setLastFiredBucket(1, 45)
        store.setLastFiredWarningLead(1, 90)
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            thresholds = { StatusThresholds(residencePermitWarningDays = 120) },
        )()
        assertTrue(reminders.isEmpty(), "the danger step already fired and must not replay")
        assertEquals(45, store.lastFiredBucket(1))
        assertEquals(120, store.lastFiredWarningLead(1))
    }

    @Test
    fun legacySevenDayMarkerIsKeptWithACustomWarningLead() = runTest {
        val now = Instant.parse("2026-06-18T00:00:00Z")
        val visa = visa(id = 1, validUntilDaysFromNow = 5, now = now, type = VisaType.RESIDENCE)
        val store = InMemoryReminderStore()
        store.setLastFiredBucket(1, 7)
        val reminders = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
            thresholds = { StatusThresholds(residencePermitWarningDays = 120) },
        )()
        assertTrue(reminders.isEmpty(), "a tighter legacy step must not replay")
        assertEquals(7, store.lastFiredBucket(1))
        assertEquals(120, store.lastFiredWarningLead(1))
    }

    @Test
    fun seedMarkersRecordsTheCurrentBucketSilentlyAndATighterBucketStillFires() = runTest {
        val now = Instant.fromEpochMilliseconds(1_700_000_000_000)
        val visa = visa(id = 1, validUntilDaysFromNow = 25, now = now)
        val store = InMemoryReminderStore()
        ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(now),
            timeZone = { TimeZone.UTC },
        ).seedMarkers()
        assertEquals(30, store.lastFiredBucket(1))
        assertTrue(
            ScanForExpiryRemindersUseCase(
                visaRepository = StubVisaRepository(listOf(visa)),
                store = store,
                clock = fixedClock(now),
                timeZone = { TimeZone.UTC },
            )().isEmpty(),
            "the already-passed bucket must not notify after restore",
        )

        val later = now + 19.days
        val next = ScanForExpiryRemindersUseCase(
            visaRepository = StubVisaRepository(listOf(visa)),
            store = store,
            clock = fixedClock(later),
            timeZone = { TimeZone.UTC },
        )()
        assertEquals(7, store.lastFiredBucket(1))
        assertEquals(6, next.single().daysUntilExpiry)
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
        // 2 days left → 7-day step fires.
        assertEquals(7, store.lastFiredBucket(1))
    }

    private fun visa(
        id: Long,
        validUntilDaysFromNow: Int,
        now: Instant,
        type: VisaType = VisaType.TOURIST,
        maxStayDays: Int? = null,
        country: String = "DE",
    ): Visa = Visa(
        id = id,
        countryCode = country,
        type = type,
        scope = VisaScope.SINGLE,
        documentNumber = null,
        issuedAt = null,
        validFrom = now - 30.days,
        validUntil = now + validUntilDaysFromNow.days,
        maxStayDays = maxStayDays,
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
        private val buckets = mutableMapOf<Long, Int>()
        private val warningLeads = mutableMapOf<Long, Int>()
        override suspend fun lastFiredBucket(visaId: Long): Int? = buckets[visaId]
        override suspend fun setLastFiredBucket(visaId: Long, bucket: Int) {
            buckets[visaId] = bucket
        }
        override suspend fun lastFiredWarningLead(visaId: Long): Int? = warningLeads[visaId]
        override suspend fun setLastFiredWarningLead(visaId: Long, warningLead: Int) {
            warningLeads[visaId] = warningLead
        }
        override suspend fun clearForVisa(visaId: Long) {
            buckets.remove(visaId)
            warningLeads.remove(visaId)
        }
        override suspend fun clearAll() {
            buckets.clear()
            warningLeads.clear()
        }
    }
}
