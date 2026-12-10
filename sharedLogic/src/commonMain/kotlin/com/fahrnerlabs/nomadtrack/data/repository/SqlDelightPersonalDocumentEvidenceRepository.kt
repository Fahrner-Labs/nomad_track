package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentEvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentEvidenceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.data.database.Personal_document_evidence as PersonalDocumentEvidenceRow

class SqlDelightPersonalDocumentEvidenceRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PersonalDocumentEvidenceRepository {

    private val queries get() = database.personalDocumentEvidenceQueries

    override fun observeForDocument(documentId: Long): Flow<List<PersonalDocumentEvidence>> =
        queries.selectByDocument(documentId).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(PersonalDocumentEvidenceRow::toDomain)
        }

    override suspend fun getAll(): List<PersonalDocumentEvidence> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(PersonalDocumentEvidenceRow::toDomain)
    }

    override suspend fun insert(
        documentId: Long,
        type: PersonalDocumentEvidenceType,
        filePath: String,
        createdAt: Instant,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertEvidence(
                document_id = documentId,
                type = type.dbValue,
                file_path = filePath,
                created_at = createdAt.toEpochMilliseconds(),
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(ioDispatcher) { queries.deleteById(id) }
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { queries.deleteAll() }
    }
}

private fun PersonalDocumentEvidenceRow.toDomain(): PersonalDocumentEvidence = PersonalDocumentEvidence(
    id = id,
    documentId = document_id,
    type = PersonalDocumentEvidenceType.fromDbValue(type),
    filePath = file_path,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
