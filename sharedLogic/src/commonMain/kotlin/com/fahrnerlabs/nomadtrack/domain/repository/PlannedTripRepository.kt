package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Planned trips + their evidence. Kept as one repository: planned-trip evidence
 * has no lifecycle of its own (it is CASCADE-deleted with its trip), so there is
 * no reason to split it the way visas/documents do.
 */
interface PlannedTripRepository {
    fun observeAll(): Flow<List<PlannedTrip>>
    suspend fun getAll(): List<PlannedTrip>
    suspend fun getById(id: Long): PlannedTrip?

    suspend fun insert(
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
        createdAt: Instant? = null,
    ): Long

    suspend fun update(
        id: Long,
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
    )

    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
    suspend fun count(): Long

    // Evidence
    fun observeEvidence(tripId: Long): Flow<List<PlannedTripEvidence>>
    suspend fun getAllEvidence(): List<PlannedTripEvidence>
    suspend fun getEvidenceById(id: Long): PlannedTripEvidence?
    suspend fun insertEvidence(
        tripId: Long,
        type: EvidenceType,
        filePath: String,
        createdAt: Instant? = null,
    ): Long
    suspend fun deleteEvidenceById(id: Long)
    suspend fun deleteAllEvidence()
}
