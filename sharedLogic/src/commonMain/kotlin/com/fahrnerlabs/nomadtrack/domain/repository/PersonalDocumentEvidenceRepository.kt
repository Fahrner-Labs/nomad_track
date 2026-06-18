package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface PersonalDocumentEvidenceRepository {
    fun observeForDocument(documentId: Long): Flow<List<PersonalDocumentEvidence>>
    suspend fun getAll(): List<PersonalDocumentEvidence>
    suspend fun insert(
        documentId: Long,
        type: PersonalDocumentEvidenceType,
        filePath: String,
        createdAt: Instant,
    ): Long
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
}
