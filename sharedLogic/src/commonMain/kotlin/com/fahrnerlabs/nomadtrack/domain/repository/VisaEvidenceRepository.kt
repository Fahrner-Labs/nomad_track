package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface VisaEvidenceRepository {
    fun observeForVisa(visaId: Long): Flow<List<VisaEvidence>>
    suspend fun getAll(): List<VisaEvidence>
    suspend fun insert(
        visaId: Long,
        type: VisaEvidenceType,
        filePath: String,
        createdAt: Instant,
    ): Long
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
}
