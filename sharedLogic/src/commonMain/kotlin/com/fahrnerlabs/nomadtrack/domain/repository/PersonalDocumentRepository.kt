package com.fahrnerlabs.nomadtrack.domain.repository

import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface PersonalDocumentRepository {
    fun observeAll(): Flow<List<PersonalDocument>>
    suspend fun getAll(): List<PersonalDocument>
    suspend fun getById(id: Long): PersonalDocument?
    suspend fun getByType(type: PersonalDocumentType): List<PersonalDocument>

    @Suppress("LongParameterList")
    suspend fun insert(
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
        createdAt: Instant? = null,
    ): Long

    @Suppress("LongParameterList")
    suspend fun update(
        id: Long,
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
    )

    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
    suspend fun count(): Long
}
