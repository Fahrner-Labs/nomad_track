package com.fahrnerlabs.nomadtrack.domain.integrity

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.usecase.ClearAllData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class ChainUserActionsTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: NomadTrackDatabase
    private lateinit var crossings: SqlDelightBorderCrossingRepository
    private lateinit var stays: SqlDelightCountryStayRepository
    private lateinit var evidence: SqlDelightEvidenceRepository
    private lateinit var pings: SqlDelightLocationPingRepository
    private lateinit var chain: SqlDelightPingChainRepository
    private lateinit var visas: SqlDelightVisaRepository
    private lateinit var visaEvidence: SqlDelightVisaEvidenceRepository
    private lateinit var documents: SqlDelightPersonalDocumentRepository
    private lateinit var documentEvidence: SqlDelightPersonalDocumentEvidenceRepository
    private lateinit var plannedTrips: SqlDelightPlannedTripRepository
    private val hasher = MessageDigestHasher()

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(400))
    }

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            it.execute(null, "PRAGMA foreign_keys=ON", 0)
            NomadTrackDatabase.Schema.create(it)
        }
        db = NomadTrackDatabase(driver)
        crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, fixedClock)
        evidence = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined)
        pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        chain = SqlDelightPingChainRepository(db, Dispatchers.Unconfined)
        visas = SqlDelightVisaRepository(db, Dispatchers.Unconfined, fixedClock)
        visaEvidence = SqlDelightVisaEvidenceRepository(db, Dispatchers.Unconfined)
        documents = SqlDelightPersonalDocumentRepository(db, Dispatchers.Unconfined, fixedClock)
        documentEvidence = SqlDelightPersonalDocumentEvidenceRepository(db, Dispatchers.Unconfined)
        plannedTrips = SqlDelightPlannedTripRepository(db, Dispatchers.Unconfined, fixedClock)
    }

    @After
    fun teardown() {
        driver.close()
    }

    @Test
    fun stayEditsSplitMergeDeleteAndEvidenceChangesLeaveSealedPingsVerified() = runBlocking {
        seedSealedDays()
        val first = stays.insertClosedStay(
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(380)),
            exitAt = Instant.fromEpochMilliseconds(day(390)),
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        val second = stays.insertClosedStay(
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(390)),
            exitAt = Instant.fromEpochMilliseconds(day(400)),
            entryLat = null,
            entryLng = null,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        val evidenceId = evidence.insert(
            type = EvidenceType.VISUAL,
            filePath = "evidence/a.jpg",
            createdAt = Instant.fromEpochMilliseconds(day(381)),
            countryCode = "DE",
            crossingId = first,
        )

        val secondHalf = stays.splitStay(first, Instant.fromEpochMilliseconds(day(385)))
        stays.mergeStays(first, secondHalf)
        stays.updateStay(
            id = first,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(381)),
            exitAt = Instant.fromEpochMilliseconds(day(390)),
            confidence = StayConfidence.HIGH,
            notes = "edited",
        )
        evidence.deleteById(evidenceId)
        stays.deleteById(second)

        assertTrue(assertIs<ChainVerification.Segments>(verify()).allVerified)
    }

    @Test
    fun deleteAllDataWipesPingsAndChainTogether() = runBlocking {
        seedSealedDays()
        val clearAll = ClearAllData(
            stayRepository = stays,
            evidenceRepository = evidence,
            pingRepository = pings,
            visaRepository = visas,
            visaEvidenceRepository = visaEvidence,
            personalDocumentRepository = documents,
            personalDocumentEvidenceRepository = documentEvidence,
            crossingsRepository = crossings,
            chainRepository = chain,
            plannedTripRepository = plannedTrips,
        )

        clearAll()

        assertEquals(0L, pings.count())
        assertEquals(0L, chain.count())
        assertIs<ChainVerification.Empty>(verify())
        Unit
    }

    private suspend fun seedSealedDays() {
        for (dayNumber in listOf(397, 398, 399)) {
            pings.insert(
                timestamp = Instant.fromEpochMilliseconds(day(dayNumber) + 1_000),
                latitude = 48.2,
                longitude = 16.3,
                accuracyMeters = 10.0,
                countryCode = "DE",
                source = PingSource.GPS,
            )
        }
        SealPingChainUseCase(pings, chain, hasher, fixedClock, Duration.ZERO)()
    }

    private suspend fun verify(): ChainVerification =
        VerifyPingChainUseCase(pings, chain, hasher)()

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
}
