package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface LocationPingRepository {
    fun observeRecent(limit: Long = DEFAULT_RECENT_LIMIT): Flow<List<LocationPing>>
    fun observeSince(from: Instant): Flow<List<LocationPing>>
    fun observeInRange(from: Instant, to: Instant): Flow<List<LocationPing>>
    suspend fun getAll(): List<LocationPing>
    suspend fun getSince(from: Instant): List<LocationPing>
    suspend fun getInRange(from: Instant, to: Instant): List<LocationPing>
    suspend fun insert(
        timestamp: Instant,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double?,
        countryCode: String?,
        source: PingSource,
        isMock: Boolean = false,
        tz: String? = null,
    ): Long

    /**
     * Bulk insert (restore path). Implementations should batch all rows into a
     * single transaction — the default one-row-per-call loop is a fallback for
     * fakes. Ids on the given pings are ignored.
     */
    suspend fun insertAll(pings: List<LocationPing>) {
        for (p in pings) {
            insert(
                timestamp = p.timestamp,
                latitude = p.latitude,
                longitude = p.longitude,
                accuracyMeters = p.accuracyMeters,
                countryCode = p.countryCode,
                source = p.source,
                isMock = p.isMock,
                tz = p.tz,
            )
        }
    }

    suspend fun count(): Long

    /** Timestamp of the oldest ping, or null when the table is empty. */
    suspend fun earliestPingAt(): Instant?

    /** All pings strictly before [cutoff], oldest first (thinning input). */
    suspend fun getBefore(cutoff: Instant): List<LocationPing>

    /** Delete specific rows (thinning). Implementations batch into one transaction. */
    suspend fun deleteByIds(ids: List<Long>)

    suspend fun deleteOlderThan(cutoff: Instant)
    suspend fun deleteAll()

    companion object {
        const val DEFAULT_RECENT_LIMIT = 50L
    }
}
