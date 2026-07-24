package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class ThinOldPingsTest {

    // ---- selectCanonicalPingIds (the future hash-chain seal set) ----

    @Test
    fun `keeps the highest-weight ping per bucket`() {
        val pings = listOf(
            ping(id = 1, atMs = hourMs(1), accuracy = 500.0), // weight 0.85
            ping(id = 2, atMs = hourMs(2), accuracy = 10.0), // weight 1.0 — winner
            ping(id = 3, atMs = hourMs(7), accuracy = 10.0), // next bucket — winner
        )
        assertEquals(setOf(2L, 3L), selectCanonicalPingIds(pings))
    }

    @Test
    fun `mock pings lose to real pings of equal accuracy`() {
        val pings = listOf(
            ping(id = 1, atMs = hourMs(1), accuracy = 10.0, isMock = true),
            ping(id = 2, atMs = hourMs(2), accuracy = 10.0),
        )
        assertEquals(setOf(2L), selectCanonicalPingIds(pings))
    }

    @Test
    fun `ties break by earlier timestamp then lower id — deterministic`() {
        val tie = listOf(
            ping(id = 5, atMs = hourMs(2), accuracy = 10.0),
            ping(id = 4, atMs = hourMs(1), accuracy = 10.0), // earlier — wins
        )
        assertEquals(setOf(4L), selectCanonicalPingIds(tie))
        assertEquals(setOf(4L), selectCanonicalPingIds(tie.reversed()))

        val sameInstant = listOf(
            ping(id = 9, atMs = hourMs(1), accuracy = 10.0),
            ping(id = 3, atMs = hourMs(1), accuracy = 10.0), // lower id — wins
        )
        assertEquals(setOf(3L), selectCanonicalPingIds(sameInstant))
    }

    @Test
    fun `different countries in the same bucket both survive`() {
        val pings = listOf(
            ping(id = 1, atMs = hourMs(1), country = "DE"),
            ping(id = 2, atMs = hourMs(2), country = "AT"),
        )
        assertEquals(setOf(1L, 2L), selectCanonicalPingIds(pings))
    }

    @Test
    fun `sparse pings are all canonical`() {
        val pings = (0 until 4).map { i -> ping(id = i.toLong(), atMs = hourMs(i * 6)) }
        assertEquals(setOf(0L, 1L, 2L, 3L), selectCanonicalPingIds(pings))
    }

    // ---- ThinOldPingsUseCase ----

    @Test
    fun `deletes only non-canonical pings older than the horizon`() = runTest {
        val now = Instant.fromEpochMilliseconds(1_000.days.inWholeMilliseconds)
        val oldBase = (now - 200.days).toEpochMilliseconds()
        val repo = FakePingRepository(
            pings = listOf(
                ping(id = 1, atMs = oldBase, accuracy = 500.0), // loses to 2
                ping(id = 2, atMs = oldBase + 1.hours.inWholeMilliseconds, accuracy = 10.0),
                ping(id = 3, atMs = (now - 10.days).toEpochMilliseconds(), accuracy = 500.0), // recent — untouched
            ),
        )
        val useCase = ThinOldPingsUseCase(repo, fixedClock(now))

        assertEquals(1, useCase())
        assertEquals(listOf(1L), repo.deleted)
    }

    @Test
    fun `second run inside the throttle window is a no-op`() = runTest {
        val now = Instant.fromEpochMilliseconds(1_000.days.inWholeMilliseconds)
        val oldBase = (now - 200.days).toEpochMilliseconds()
        val repo = FakePingRepository(
            pings = listOf(
                ping(id = 1, atMs = oldBase, accuracy = 500.0),
                ping(id = 2, atMs = oldBase + 1.hours.inWholeMilliseconds, accuracy = 10.0),
            ),
        )
        val useCase = ThinOldPingsUseCase(repo, fixedClock(now))

        assertEquals(1, useCase())
        assertEquals(0, useCase())
        assertEquals(1, repo.getBeforeCalls)
    }

    // ---- helpers ----

    private fun hourMs(h: Int): Long = h.toLong() * 60 * 60 * 1000

    private fun ping(
        id: Long,
        atMs: Long,
        accuracy: Double? = 10.0,
        country: String? = "DE",
        isMock: Boolean = false,
    ): LocationPing = LocationPing(
        id = id,
        timestamp = Instant.fromEpochMilliseconds(atMs),
        latitude = 0.0,
        longitude = 0.0,
        accuracyMeters = accuracy,
        countryCode = country,
        source = PingSource.GPS,
        isMock = isMock,
        tz = null,
    )

    private fun fixedClock(at: Instant) = object : Clock {
        override fun now(): Instant = at
    }

    private class FakePingRepository(private val pings: List<LocationPing>) : LocationPingRepository {
        val deleted = mutableListOf<Long>()
        var getBeforeCalls = 0

        override suspend fun getBefore(cutoff: Instant): List<LocationPing> {
            getBeforeCalls++
            return pings.filter { it.timestamp < cutoff }
        }

        override suspend fun deleteByIds(ids: List<Long>) {
            deleted += ids
        }

        override suspend fun earliestPingAt(): Instant? = pings.minOfOrNull { it.timestamp }

        override fun observeRecent(limit: Long): Flow<List<LocationPing>> = error("unused")
        override fun observeSince(from: Instant): Flow<List<LocationPing>> = error("unused")
        override fun observeInRange(from: Instant, to: Instant): Flow<List<LocationPing>> = error("unused")
        override suspend fun getAll(): List<LocationPing> = error("unused")
        override suspend fun getSince(from: Instant): List<LocationPing> = error("unused")
        override suspend fun getInRange(from: Instant, to: Instant): List<LocationPing> = error("unused")
        override suspend fun insert(
            timestamp: Instant,
            latitude: Double,
            longitude: Double,
            accuracyMeters: Double?,
            countryCode: String?,
            source: PingSource,
            isMock: Boolean,
            tz: String?,
        ): Long = error("unused")

        override suspend fun count(): Long = error("unused")
        override suspend fun deleteOlderThan(cutoff: Instant) = error("unused")
        override suspend fun deleteAll() = error("unused")
    }
}
