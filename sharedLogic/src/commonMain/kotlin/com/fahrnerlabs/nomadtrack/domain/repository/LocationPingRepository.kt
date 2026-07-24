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
    suspend fun count(): Long
    suspend fun deleteOlderThan(cutoff: Instant)
    suspend fun deleteAll()

    companion object {
        const val DEFAULT_RECENT_LIMIT = 50L
    }
}
