package com.fahrnerlabs.nomadtrack.domain.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

class BackupRestoreAtomicityTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(400))
    }

    private class Db {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            it.execute(null, "PRAGMA foreign_keys=ON", 0)
            NomadTrackDatabase.Schema.create(it)
        }
        val database = NomadTrackDatabase(driver)
    }

    private val openDbs = mutableListOf<Db>()

    private fun newDb(): Db = Db().also(openDbs::add)

    @After
    fun teardown() {
        openDbs.forEach { it.driver.close() }
    }

    @Test
    fun failureInTheMiddleOfRestoreRollsBackAndLeavesOldDataIntact() = runBlocking {
        val db = newDb()
        val crossings = SqlDelightBorderCrossingRepository(db.database, Dispatchers.Unconfined)
        val pings = SqlDelightLocationPingRepository(db.database, Dispatchers.Unconfined)
        val evidence = SqlDelightEvidenceRepository(db.database, Dispatchers.Unconfined)

        crossings.insert(
            departureAt = Instant.fromEpochMilliseconds(day(1)),
            arrivalAt = Instant.fromEpochMilliseconds(day(1)),
            fromCountryCode = null,
            toCountryCode = "DE",
            notes = "old row",
            source = CrossingSource.BASELINE,
            createdAt = Instant.fromEpochMilliseconds(day(1)),
        )
        pings.insert(
            timestamp = Instant.fromEpochMilliseconds(day(2)),
            latitude = 52.5,
            longitude = 13.4,
            accuracyMeters = 10.0,
            countryCode = "DE",
            source = PingSource.GPS,
        )
        evidence.insert(
            type = EvidenceType.DAILY_ACTIVITY,
            filePath = "evidence/old.jpg",
            createdAt = Instant.fromEpochMilliseconds(day(3)),
        )

        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(300),
            stays = emptyList(),
            evidence = listOf(
                BackupEvidence(
                    id = 1,
                    type = "daily_activity",
                    filePath = "evidence/new.jpg",
                    createdAtEpochMs = day(200),
                    countryCode = "FR",
                ),
            ),
            pings = listOf(
                BackupPing(
                    id = 1,
                    timestampEpochMs = day(201),
                    latitude = 48.8,
                    longitude = 2.3,
                    accuracyMeters = 20.0,
                    countryCode = "FR",
                    source = "gps",
                ),
            ),
            crossings = listOf(
                BackupCrossing(
                    id = 1,
                    departureAtEpochMs = day(199),
                    arrivalAtEpochMs = day(199),
                    fromCountryCode = null,
                    toCountryCode = "FR",
                    notes = "new row",
                    source = "manual",
                    createdAtEpochMs = day(199),
                ),
            ),
        )

        val realTransaction = SqlDelightBackupRestoreTransaction(db.database, Dispatchers.Unconfined, fixedClock)
        val failingTransaction = object : BackupRestoreTransaction {
            override suspend fun <T> run(block: BackupRestoreTransactionScope.() -> T): T =
                realTransaction.run {
                    val proxy = object : BackupRestoreTransactionScope by this {
                        override fun insertPings(pings: List<LocationPing>) {
                            error("disk full")
                        }
                    }
                    proxy.block()
                }
        }

        val error = assertFailsWith<IllegalStateException> {
            BackupRestorer(failingTransaction).restore(
                manifest = manifest,
                stayEvidenceFileResolver = { _, e -> e.filePath },
                visaEvidenceFileResolver = { _, e -> e.filePath },
                personalDocumentEvidenceFileResolver = { _, e -> e.filePath },
            )
        }
        assertEquals("disk full", error.message)

        assertEquals(
            listOf("DE"),
            crossings.getAll().map { it.toCountryCode },
            "the old crossing must survive a failed restore",
        )
        assertEquals(
            listOf("old row"),
            crossings.getAll().map { it.notes },
        )
        assertEquals(
            listOf(day(2)),
            pings.getAll().map { it.timestamp.toEpochMilliseconds() },
            "the old ping must survive a failed restore",
        )
        assertEquals(
            listOf("evidence/old.jpg"),
            evidence.getAll().map { it.filePath },
            "the old evidence row must survive a failed restore",
        )
    }

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
}
