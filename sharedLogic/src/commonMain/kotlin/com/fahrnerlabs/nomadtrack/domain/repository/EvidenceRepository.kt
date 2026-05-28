package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

interface EvidenceRepository {
    fun observeForStay(stayId: Long): Flow<List<Evidence>>

    /**
     * Plan 7 commit 6: the new stay-scoped evidence query. Returns evidence
     * whose [country_code] matches [country] AND whose date range overlaps
     * `[fromAt, toAt]` (or is null-dated and therefore uniform-across-stay).
     * Excludes crossing-attached evidence (those belong to a [BorderCrossing],
     * not to a stay). Use this instead of [observeForStay] for new code —
     * the legacy method survives only for stay_id-soft-referenced data
     * until that column gets dropped in a follow-up commit.
     */
    fun observeForCountryWindow(country: String, fromAt: Instant, toAt: Instant): Flow<List<Evidence>>

    fun observeAll(): Flow<List<Evidence>>
    suspend fun getForStay(stayId: Long): List<Evidence>
    suspend fun getAll(): List<Evidence>
    suspend fun insert(
        stayId: Long?,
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
    suspend fun reparent(fromStayId: Long, toStayId: Long)
}
