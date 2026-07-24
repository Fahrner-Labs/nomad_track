package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface BorderCrossingRepository {
    fun observeAll(): Flow<List<BorderCrossing>>
    suspend fun getAll(): List<BorderCrossing>
    suspend fun getById(id: Long): BorderCrossing?
    suspend fun insert(
        departureAt: Instant,
        arrivalAt: Instant,
        fromCountryCode: String?,
        toCountryCode: String?,
        notes: String? = null,
        source: CrossingSource = CrossingSource.MANUAL,
        createdAt: Instant,
        tz: String? = null,
    ): Long

    /**
     * Bulk insert (restore path); returns the new ids in input order so callers
     * can remap references. Implementations should batch into one transaction —
     * the default loop is a fallback for fakes. Ids on the inputs are ignored.
     */
    suspend fun insertAll(crossings: List<BorderCrossing>): List<Long> = crossings.map { c ->
        insert(
            departureAt = c.departureAt,
            arrivalAt = c.arrivalAt,
            fromCountryCode = c.fromCountryCode,
            toCountryCode = c.toCountryCode,
            notes = c.notes,
            source = c.source,
            createdAt = c.createdAt,
            tz = c.tz,
        )
    }

    suspend fun update(
        id: Long,
        departureAt: Instant,
        arrivalAt: Instant,
        fromCountryCode: String?,
        toCountryCode: String?,
        notes: String?,
        source: CrossingSource,
    )
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
    suspend fun count(): Long
}
