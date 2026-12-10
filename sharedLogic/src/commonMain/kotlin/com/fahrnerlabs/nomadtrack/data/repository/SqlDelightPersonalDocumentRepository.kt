package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.data.database.Personal_documents as PersonalDocumentRow

class SqlDelightPersonalDocumentRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) : PersonalDocumentRepository {

    private val queries get() = database.personalDocumentsQueries

    override fun observeAll(): Flow<List<PersonalDocument>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(PersonalDocumentRow::toDomain)
        }

    override suspend fun getAll(): List<PersonalDocument> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(PersonalDocumentRow::toDomain)
    }

    override suspend fun getById(id: Long): PersonalDocument? = withContext(ioDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getByType(type: PersonalDocumentType): List<PersonalDocument> =
        withContext(ioDispatcher) {
            queries.selectByType(type.dbValue).executeAsList().map(PersonalDocumentRow::toDomain)
        }

    override suspend fun insert(
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
        createdAt: Instant?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertDocument(
                type = type.dbValue,
                country_code = countryCode,
                document_number = documentNumber,
                full_name = fullName,
                nationality = nationality,
                issued_at = issuedAt?.toEpochMilliseconds(),
                valid_until = validUntil?.toEpochMilliseconds(),
                notes = notes,
                // createdAt is provenance: restore passes the original creation time
                // so a backup round-trip doesn't re-stamp records as new.
                created_at = (createdAt ?: clock.now()).toEpochMilliseconds(),
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun update(
        id: Long,
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
    ) {
        withContext(ioDispatcher) {
            queries.updateDocument(
                type = type.dbValue,
                country_code = countryCode,
                document_number = documentNumber,
                full_name = fullName,
                nationality = nationality,
                issued_at = issuedAt?.toEpochMilliseconds(),
                valid_until = validUntil?.toEpochMilliseconds(),
                notes = notes,
                id = id,
            )
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(ioDispatcher) { queries.deleteById(id) }
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { queries.deleteAll() }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        queries.countAll().executeAsOne()
    }
}

private fun PersonalDocumentRow.toDomain(): PersonalDocument = PersonalDocument(
    id = id,
    type = PersonalDocumentType.fromDbValue(type),
    countryCode = country_code,
    documentNumber = document_number,
    fullName = full_name,
    nationality = nationality,
    issuedAt = issued_at?.let(Instant::fromEpochMilliseconds),
    validUntil = valid_until?.let(Instant::fromEpochMilliseconds),
    notes = notes,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
