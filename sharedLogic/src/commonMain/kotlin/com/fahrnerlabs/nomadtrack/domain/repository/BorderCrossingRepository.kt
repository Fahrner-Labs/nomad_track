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
