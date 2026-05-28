package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

interface EvidenceRepository {
    /**
     * Returns evidence whose [Evidence.countryCode] matches [country] AND
     * whose date range overlaps `[fromAt, toAt]` (or is null-dated and
     * therefore uniform-across-stay). Excludes crossing-attached evidence
     * (those belong to a `BorderCrossing`, not to a stay).
     */
    fun observeForCountryWindow(country: String, fromAt: Instant, toAt: Instant): Flow<List<Evidence>>

    /** Returns evidence anchored to a specific [com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing]. */
    fun observeForCrossing(crossingId: Long): Flow<List<Evidence>>

    fun observeAll(): Flow<List<Evidence>>
    suspend fun getAll(): List<Evidence>
    suspend fun insert(
        type: EvidenceType,
        filePath: String,
        createdAt: Instant,
        latitude: Double? = null,
        longitude: Double? = null,
        geotagCountryCode: String? = null,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
        countryCode: String? = null,
        crossingId: Long? = null,
    ): Long
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
}
