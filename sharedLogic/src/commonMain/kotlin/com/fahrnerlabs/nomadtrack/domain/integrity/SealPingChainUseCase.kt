package com.fahrnerlabs.nomadtrack.domain.integrity

import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PingChainRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Appends every unsealed, finished UTC day to the integrity chain (plan 8).
 * A day is sealable once it has ended in UTC; the seal digests the day's
 * canonical ping subset, so later thinning never invalidates it. Empty days
 * seal too — the chain is continuous from the first ping day, making a
 * silently deleted day detectable as a GAP.
 *
 * Runs from the tracking service before thinning, self-throttled; safe to
 * call opportunistically.
 */
class SealPingChainUseCase(
    private val pingRepository: LocationPingRepository,
    private val chainRepository: PingChainRepository,
    private val hasher: Hasher,
    private val clock: Clock = Clock.System,
    private val minInterval: Duration = DEFAULT_MIN_INTERVAL,
) {
    private val mutex = Mutex()
    private var lastRunAt: Instant? = null

    /** Seals pending days; returns how many were sealed this pass. */
    suspend operator fun invoke(): Int = mutex.withLock {
        val now = clock.now()
        val last = lastRunAt
        if (last != null && now - last < minInterval) return 0
        lastRunAt = now

        val todayUtc = now.toUtcEpochDay()
        val lastSealed = chainRepository.lastSealed()
        val firstDay = lastSealed?.let { it.dayEpoch + 1 }
            ?: pingRepository.earliestPingAt()?.toUtcEpochDay()
            ?: return 0
        if (firstDay >= todayUtc) return 0

        val pings = pingRepository.getInRange(
            from = Instant.fromEpochMilliseconds(firstDay * MS_PER_UTC_DAY),
            to = Instant.fromEpochMilliseconds(todayUtc * MS_PER_UTC_DAY),
        )
        val byDay = pings.groupBy { it.timestamp.toUtcEpochDay() }

        var prev = lastSealed?.chainHash ?: GENESIS_HASH
        val sealed = (firstDay until todayUtc).map { day ->
            val lines = canonicalPingsForDigest(byDay[day].orEmpty())
            val digest = dayDigest(day, lines, hasher)
            val link = chainHash(prev, day, digest, hasher)
            SealedDay(
                dayEpoch = day,
                digest = digest,
                prevHash = prev,
                chainHash = link,
                pingCount = lines.size,
                sealedAt = now,
            ).also { prev = link }
        }
        chainRepository.appendAll(sealed)
        sealed.size
    }

    companion object {
        val DEFAULT_MIN_INTERVAL: Duration = 6.hours
    }
}
