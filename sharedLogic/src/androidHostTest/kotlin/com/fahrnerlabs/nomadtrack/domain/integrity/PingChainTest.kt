package com.fahrnerlabs.nomadtrack.domain.integrity

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.usecase.ThinOldPingsUseCase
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

/**
 * Integrity-chain regression tests (plan 8) against a real in-memory DB and
 * real SHA-256 — the properties under test (id-independence, thinning
 * immunity, tamper detection) live in exactly the layers fakes would hide.
 */
class PingChainTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: NomadTrackDatabase
    private lateinit var pings: SqlDelightLocationPingRepository
    private lateinit var chain: SqlDelightPingChainRepository
    private val hasher = MessageDigestHasher()

    // "Now" = midday of epoch day 40 UTC.
    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(40) + 12 * HOUR_MS)
    }

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NomadTrackDatabase.Schema.create(driver)
        db = NomadTrackDatabase(driver)
        pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        chain = SqlDelightPingChainRepository(db, Dispatchers.Unconfined)
    }

    @After
    fun teardown() {
        driver.close()
    }

    private fun sealer(minInterval: Duration = Duration.ZERO) =
        SealPingChainUseCase(pings, chain, hasher, fixedClock, minInterval)

    private fun verifier() = VerifyPingChainUseCase(pings, chain, hasher)

    // ---- sealing ----

    @Test
    fun `seals every finished day from the first ping, including empty days`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(39) + 2 * HOUR_MS, country = "AT") // day 38 empty

        assertEquals(3, sealer()())

        val sealed = chain.getAll()
        assertEquals(listOf(37L, 38L, 39L), sealed.map { it.dayEpoch })
        assertEquals(listOf(1, 0, 1), sealed.map { it.pingCount })
        assertEquals(GENESIS_HASH, sealed.first().prevHash)
        assertEquals(sealed[0].chainHash, sealed[1].prevHash)
        assertEquals(sealed[1].chainHash, sealed[2].prevHash)
    }

    @Test
    fun `never seals the running day and is idempotent`() = runBlocking {
        insertPing(atMs = day(40) + HOUR_MS, country = "DE") // today — not sealable

        assertEquals(0, sealer()())
        insertPing(atMs = day(39) + HOUR_MS, country = "DE")
        assertEquals(1, sealer()())
        assertEquals(0, sealer()())
        assertEquals(1, chain.count())
    }

    // ---- verification ----

    @Test
    fun `verifies a healthy chain`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(38) + HOUR_MS, country = "AT")
        sealer()()

        val result = verifier()()
        val verified = assertIs<ChainVerification.Verified>(result)
        assertEquals(3, verified.sealedDays)
        assertEquals(64, verified.headHash.length)
    }

    @Test
    fun `modifying a ping on a sealed day breaks the chain with DATA`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        sealer()()

        driver.execute(null, "UPDATE location_pings SET country_code = 'AT'", 0)

        val result = verifier()()
        val broken = assertIs<ChainVerification.Broken>(result)
        assertEquals(ChainVerification.Broken.Reason.DATA, broken.reason)
        assertEquals(37, broken.atDay.toEpochDays())
    }

    @Test
    fun `inserting a ping into a sealed day breaks the chain with DATA`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        sealer()()

        insertPing(atMs = day(37) + 20 * HOUR_MS, country = "DE")

        assertIs<ChainVerification.Broken>(verifier()()).let {
            assertEquals(ChainVerification.Broken.Reason.DATA, it.reason)
        }
    }

    @Test
    fun `deleting a sealed day's row breaks the chain with GAP`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(39) + HOUR_MS, country = "DE")
        sealer()()

        driver.execute(null, "DELETE FROM ping_chain WHERE day_epoch = 38", 0)

        assertIs<ChainVerification.Broken>(verifier()()).let {
            assertEquals(ChainVerification.Broken.Reason.GAP, it.reason)
            assertEquals(38, it.atDay.toEpochDays())
        }
    }

    @Test
    fun `editing a chain row breaks the chain with LINK or ROW`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(38) + HOUR_MS, country = "AT")
        sealer()()

        driver.execute(null, "UPDATE ping_chain SET chain_hash = 'forged' WHERE day_epoch = 37", 0)

        assertIs<ChainVerification.Broken>(verifier()()).let {
            assertTrue(
                it.reason == ChainVerification.Broken.Reason.LINK ||
                    it.reason == ChainVerification.Broken.Reason.ROW,
            )
        }
    }

    // ---- the load-bearing interplays ----

    @Test
    fun `thinning after sealing keeps the chain verifiable`() = runBlocking {
        // Two pings in the same 3h bucket on day 37 — one canonical, one not.
        insertPing(atMs = day(37) + HOUR_MS, country = "DE", accuracy = 10.0)
        insertPing(atMs = day(37) + HOUR_MS + 60_000, country = "DE", accuracy = 500.0)
        sealer()()
        assertIs<ChainVerification.Verified>(verifier()())

        val thinner = ThinOldPingsUseCase(
            pingRepository = pings,
            clock = fixedClock,
            horizon = Duration.ZERO,
            minInterval = Duration.ZERO,
        )
        assertEquals(1, thinner())

        assertIs<ChainVerification.Verified>(verifier()())
        Unit
    }

    @Test
    fun `restore-style id reassignment does not affect verification`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(38) + HOUR_MS, country = "AT")
        sealer()()

        // Restore re-inserts pings with fresh AUTOINCREMENT ids.
        driver.execute(null, "UPDATE location_pings SET id = id + 1000", 0)

        assertIs<ChainVerification.Verified>(verifier()())
        Unit
    }

    @Test
    fun `sealing after thinning produces the same digest as sealing before`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE", accuracy = 10.0)
        insertPing(atMs = day(37) + HOUR_MS + 60_000, country = "DE", accuracy = 500.0)
        sealer()()
        val sealedBefore = chain.getAll().single { it.dayEpoch == 37L }

        // Rewind: wipe the chain, thin, reseal — digest must be identical.
        chain.deleteAll()
        ThinOldPingsUseCase(pings, fixedClock, horizon = Duration.ZERO, minInterval = Duration.ZERO)()
        sealer()()
        val sealedAfter = chain.getAll().single { it.dayEpoch == 37L }

        assertEquals(sealedBefore.digest, sealedAfter.digest)
        assertEquals(sealedBefore.chainHash, sealedAfter.chainHash)
    }

    // ---- helpers ----

    private suspend fun insertPing(
        atMs: Long,
        country: String?,
        accuracy: Double? = 10.0,
    ): Long = pings.insert(
        timestamp = Instant.fromEpochMilliseconds(atMs),
        latitude = 48.2,
        longitude = 16.37,
        accuracyMeters = accuracy,
        countryCode = country,
        source = PingSource.GPS,
    )

    private companion object {
        const val HOUR_MS = 3_600_000L
        fun day(n: Int): Long = n * MS_PER_UTC_DAY
    }
}
