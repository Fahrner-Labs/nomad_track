package com.fahrnerlabs.nomadtrack.domain.integrity

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.usecase.ThinOldPingsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
        val segments = assertIs<ChainVerification.Segments>(result)
        assertTrue(segments.allVerified)
        val only = assertIs<ChainSegment.Verified>(segments.segments.single())
        assertEquals(37, only.fromDay.toEpochDays().toInt())
        assertEquals(39, only.toDay.toEpochDays().toInt())
        assertEquals(3, only.sealedDays)
        assertEquals(64, only.headHash.length)
        assertEquals(chain.getAll().last().chainHash, only.headHash)
    }

    @Test
    fun `modifying a ping on a sealed day breaks the chain with DATA`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        sealer()()

        driver.execute(null, "UPDATE location_pings SET country_code = 'AT'", 0)

        assertSummary(verifier()(), "B#37-37:DATA", "V#38-39")
    }

    @Test
    fun `inserting a ping into a sealed day breaks the chain with DATA`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        sealer()()

        insertPing(atMs = day(37) + 20 * HOUR_MS, country = "DE")

        assertSummary(verifier()(), "B#37-37:DATA", "V#38-39")
    }

    @Test
    fun dataBreakKeepsLaterSealedDaysVerified() = runBlocking {
        insertThreeDayChain()
        driver.execute(
            null,
            "UPDATE location_pings SET country_code = 'US' WHERE timestamp >= ${day(38)} AND timestamp < ${day(39)}",
            0,
        )

        val result = verifier()()
        assertSummary(result, "V#37-37", "B#38-38:DATA", "V#39-39")
        val segments = assertIs<ChainVerification.Segments>(result)
        assertEquals(2, segments.verifiedDays)
        assertEquals(1, segments.brokenDays)
        assertFalse(segments.allVerified)
    }

    @Test
    fun everyBrokenDayIsReportedAndVerifiedRangesStayAroundThem() = runBlocking {
        insertThreeDayChain()
        driver.execute(null, "UPDATE location_pings SET country_code = 'AT' WHERE timestamp >= ${day(37)} AND timestamp < ${day(38)}", 0)
        driver.execute(null, "UPDATE location_pings SET country_code = 'AT' WHERE timestamp >= ${day(39)} AND timestamp < ${day(40)}", 0)

        assertSummary(verifier()(), "B#37-37:DATA", "V#38-38", "B#39-39:DATA")
    }

    @Test
    fun `deleting a sealed day's row breaks the chain with GAP`() = runBlocking {
        insertThreeDayChain()

        driver.execute(null, "DELETE FROM ping_chain WHERE day_epoch = 38", 0)

        val result = verifier()()
        assertSummary(result, "V#37-37", "B#38-38:GAP", "V#39-39")
        val last = assertIs<ChainSegment.Verified>(
            assertIs<ChainVerification.Segments>(result).segments.last(),
        )
        assertEquals(chain.getAll().last().chainHash, last.headHash)
    }

    @Test
    fun multiDayGapIsOneBrokenRangeAndNextRowStartsVerifiedRange() = runBlocking {
        insertPing(atMs = day(36) + HOUR_MS, country = "DE")
        insertPing(atMs = day(39) + HOUR_MS, country = "DE")
        sealer()() // seals 36, 37, 38, 39

        driver.execute(null, "DELETE FROM ping_chain WHERE day_epoch IN (37, 38)", 0)

        assertSummary(verifier()(), "V#36-36", "B#37-38:GAP", "V#39-39")
    }

    @Test
    fun `editing a chain row breaks the chain with LINK or ROW`() = runBlocking {
        insertThreeDayChain()

        driver.execute(null, "UPDATE ping_chain SET chain_hash = 'forged' WHERE day_epoch = 37", 0)

        // 37 ROW (its stored hash no longer matches its own fields); 38 LINK (its prev_hash
        // points to the original head of 37); 39 still verifies from its own intact link.
        assertSummary(verifier()(), "B#37-37:ROW", "B#38-38:LINK", "V#39-39")
    }

    @Test
    fun editingPrevHashReportsLinkAndLaterRowsContinueFromStoredHash() = runBlocking {
        insertThreeDayChain()

        driver.execute(null, "UPDATE ping_chain SET prev_hash = 'forged' WHERE day_epoch = 37", 0)

        // 37 LINK wins over ROW; 38 links to 37's unchanged stored chain_hash, so it verifies.
        assertSummary(verifier()(), "B#37-37:LINK", "V#38-39")
    }

    // ---- the load-bearing interplays ----

    @Test
    fun `thinning after sealing keeps the chain verifiable`() = runBlocking {
        // Two pings in the same 3h bucket on day 37 — one canonical, one not.
        insertPing(atMs = day(37) + HOUR_MS, country = "DE", accuracy = 10.0)
        insertPing(atMs = day(37) + HOUR_MS + 60_000, country = "DE", accuracy = 500.0)
        sealer()()
        assertTrue(assertIs<ChainVerification.Segments>(verifier()()).allVerified)

        val thinner = ThinOldPingsUseCase(
            pingRepository = pings,
            clock = fixedClock,
            horizon = Duration.ZERO,
            minInterval = Duration.ZERO,
        )
        assertEquals(1, thinner())

        assertTrue(assertIs<ChainVerification.Segments>(verifier()()).allVerified)
        Unit
    }

    @Test
    fun `restore-style id reassignment does not affect verification`() = runBlocking {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(38) + HOUR_MS, country = "AT")
        sealer()()

        // Restore re-inserts pings with fresh AUTOINCREMENT ids.
        driver.execute(null, "UPDATE location_pings SET id = id + 1000", 0)

        assertTrue(assertIs<ChainVerification.Segments>(verifier()()).allVerified)
        Unit
    }

    @Test
    fun utcDayBoundaryFollowsUtcNotTheDeviceZone() {
        val utcMidnight = Instant.parse("2026-09-11T00:00:00Z")
        assertEquals(LocalDate(2026, 9, 11).toEpochDays(), utcMidnight.toUtcEpochDay())
        val justBefore = Instant.parse("2026-09-10T23:59:59.999Z")
        assertEquals(LocalDate(2026, 9, 10).toEpochDays(), justBefore.toUtcEpochDay())
        val localMidnightInUtcPlus7 = Instant.parse("2026-09-10T17:00:00Z")
        assertEquals(LocalDate(2026, 9, 10).toEpochDays(), localMidnightInUtcPlus7.toUtcEpochDay())
    }

    @Test
    fun pingJustBeforeUtcMidnightIsSealedInItsOwnDay() = runBlocking {
        insertPing(atMs = day(37) + MS_PER_UTC_DAY - 1, country = "DE")
        val clock = object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(day(38))
        }
        val sealer = SealPingChainUseCase(pings, chain, hasher, clock, Duration.ZERO)
        assertEquals(1, sealer())
        val sealed = chain.getAll().single()
        assertEquals(37L, sealed.dayEpoch)
        assertEquals(1, sealed.pingCount)
        assertTrue(assertIs<ChainVerification.Segments>(verifier()()).allVerified)
    }

    @Test
    fun latePingOnSealedDayBreaksOnlyThatDayWithData() = runBlocking {
        insertThreeDayChain()
        insertPing(atMs = day(38) + 20 * HOUR_MS, country = "DE")

        assertSummary(verifier()(), "V#37-37", "B#38-38:DATA", "V#39-39")
    }

    @Test
    fun thinningWithCutoffInside3hBucketKeepsSealedDayVerifiable() = runBlocking {
        val bucketStart = day(37) + 3 * HOUR_MS
        insertPing(atMs = bucketStart + 20 * MINUTE_MS, country = "DE", accuracy = 500.0)
        insertPing(atMs = bucketStart + 40 * MINUTE_MS, country = "DE", accuracy = 500.0)
        insertPing(atMs = bucketStart + 130 * MINUTE_MS, country = "DE", accuracy = 10.0)
        sealer()()

        val thinner = ThinOldPingsUseCase(
            pingRepository = pings,
            clock = object : Clock {
                override fun now(): Instant = Instant.fromEpochMilliseconds(bucketStart + 90 * MINUTE_MS)
            },
            horizon = Duration.ZERO,
            minInterval = Duration.ZERO,
        )
        assertEquals(1, thinner())

        assertEquals(2, pings.count().toInt())
        assertTrue(assertIs<ChainVerification.Segments>(verifier()()).allVerified)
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

    private suspend fun insertThreeDayChain() {
        insertPing(atMs = day(37) + HOUR_MS, country = "DE")
        insertPing(atMs = day(38) + HOUR_MS, country = "AT")
        insertPing(atMs = day(39) + HOUR_MS, country = "FR")
        sealer()()
    }

    private fun assertSummary(result: ChainVerification, vararg expected: String) {
        assertEquals(expected.toList(), summary(result))
    }

    private fun summary(result: ChainVerification): List<String> =
        assertIs<ChainVerification.Segments>(result).segments.map { segment ->
            val range = "${segment.fromDay.toEpochDays()}-${segment.toDay.toEpochDays()}"
            when (segment) {
                is ChainSegment.Verified -> "V#$range"
                is ChainSegment.Broken -> "B#$range:${segment.reason}"
            }
        }

    private companion object {
        const val HOUR_MS = 3_600_000L
        const val MINUTE_MS = 60_000L
        fun day(n: Int): Long = n * MS_PER_UTC_DAY
    }
}
