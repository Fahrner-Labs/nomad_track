package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidence
import com.fahrnerlabs.nomadtrack.domain.model.VisaEvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaEvidenceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.data.database.Visa_evidence as VisaEvidenceRow

class SqlDelightVisaEvidenceRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : VisaEvidenceRepository {

    private val queries get() = database.visaEvidenceQueries

    override fun observeForVisa(visaId: Long): Flow<List<VisaEvidence>> =
        queries.selectByVisa(visaId).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(VisaEvidenceRow::toDomain)
        }

    override suspend fun getAll(): List<VisaEvidence> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(VisaEvidenceRow::toDomain)
    }

    override suspend fun insert(
        visaId: Long,
        type: VisaEvidenceType,
        filePath: String,
        createdAt: Instant,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertEvidence(
                visa_id = visaId,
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

private fun VisaEvidenceRow.toDomain(): VisaEvidence = VisaEvidence(
    id = id,
    visaId = visa_id,
    type = VisaEvidenceType.fromDbValue(type),
    filePath = file_path,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
