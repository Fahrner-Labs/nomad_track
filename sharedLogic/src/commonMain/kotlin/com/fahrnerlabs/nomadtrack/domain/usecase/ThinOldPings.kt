package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Ping retention (review §3.4): raw pings were never pruned, so backups,
 * restores, and health scans touched an ever-growing table. Pings older than
 * [ThinOldPingsUseCase.horizon] are thinned down to the *canonical subset* —
 * the highest-weight ping per (country, 3-hour UTC window) — and the rest
 * deleted. What survives are genuine raw GPS records, not aggregates, so the
 * evidentiary value of the history is preserved.
 *
 * **Lossless for day-confidence scoring (within tolerance):** scoring
 * ([calculateDayConfidence]) consumes the max [effectivePingWeight] per
 * 6-hour bucket of the stay's attribution-zone day. Keeping the best ping per
 * 3-hour *UTC* window guarantees a bucket that had pings still has one after
 * thinning for whole-hour zone offsets; for :30/:45-offset zones a boundary-
 * straddling window can in rare cases move one bucket's winner — bounded at
 * one bucket of one old day. Per-country grouping keeps both sides of a
 * border day alive. `pingCount` on old days shrinks by design.
 *
 * **Tamper-evidence contract:** the planned hash-chain feature must seal a
 * day's digest over exactly this canonical subset ([selectCanonicalPingIds]
 * is deterministic: weight, then earlier timestamp, then lower id). Thinning
 * then only ever deletes records that were never part of a sealed digest, so
 * sealed days stay verifiable after pruning. Do not chain raw inserts.
 */
class ThinOldPingsUseCase(
    private val pingRepository: LocationPingRepository,
    private val clock: Clock = Clock.System,
    private val horizon: Duration = DEFAULT_HORIZON,
    private val minInterval: Duration = DEFAULT_MIN_INTERVAL,
) {
    private val mutex = Mutex()
    private var lastRunAt: Instant? = null

    /**
     * Thins pings older than [horizon]; returns the number of rows deleted.
     * Self-throttling: callers may invoke this opportunistically (per ping,
     * per service start) — actual work runs at most once per [minInterval]
     * per process.
     */
    suspend operator fun invoke(): Int = mutex.withLock {
        val now = clock.now()
        val last = lastRunAt
        if (last != null && now - last < minInterval) return 0
        lastRunAt = now

        val old = pingRepository.getBefore(now - horizon)
        if (old.isEmpty()) return 0
        val keep = selectCanonicalPingIds(old)
        val doomed = old.mapNotNull { p -> p.id.takeIf { it !in keep } }
        if (doomed.isNotEmpty()) pingRepository.deleteByIds(doomed)
        doomed.size
    }

    companion object {
        val DEFAULT_HORIZON: Duration = 180.days
        val DEFAULT_MIN_INTERVAL: Duration = 24.hours
    }
}

/**
 * The ids of the pings that survive thinning: per (country, [bucketMs] UTC
 * window), the ping with the highest [effectivePingWeight]; ties broken by
 * earlier timestamp, then lower id. Pure and deterministic — the future
 * hash-chain seals daily digests over exactly this selection, so any change
 * to this function is a breaking change to sealed history.
 */
fun selectCanonicalPingIds(
    pings: List<LocationPing>,
    bucketMs: Long = THINNING_BUCKET_MS,
): Set<Long> = pings
    .groupBy { it.countryCode to it.timestamp.toEpochMilliseconds().floorDiv(bucketMs) }
    .values
    .map { bucket ->
        bucket
            .sortedWith(
                compareByDescending<LocationPing> { effectivePingWeight(it) }
                    .thenBy { it.timestamp }
                    .thenBy { it.id },
            )
            .first()
            .id
    }
    .toSet()

/** 3 h — half a scoring bucket, so zone-shifted 6 h buckets keep coverage. */
const val THINNING_BUCKET_MS: Long = 3 * 60 * 60 * 1000L
