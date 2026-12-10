package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.database.Visas
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

class SqlDelightVisaRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) : VisaRepository {

    private val queries get() = database.visasQueries

    override fun observeAll(): Flow<List<Visa>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(Visas::toDomain)
        }

    override suspend fun getAll(): List<Visa> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(Visas::toDomain)
    }

    override suspend fun getById(id: Long): Visa? = withContext(ioDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getByCountry(countryCode: String): List<Visa> = withContext(ioDispatcher) {
        queries.selectByCountry(countryCode).executeAsList().map(Visas::toDomain)
    }

    override suspend fun getActiveAt(instant: Instant): List<Visa> = withContext(ioDispatcher) {
        queries.selectActiveAt(instant.toEpochMilliseconds())
            .executeAsList()
            .map(Visas::toDomain)
    }

    override suspend fun insert(
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
        createdAt: Instant?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertVisa(
                country_code = countryCode,
                type = type.dbValue,
                scope = scope.dbValue,
                document_number = documentNumber,
                issued_at = issuedAt?.toEpochMilliseconds(),
                valid_from = validFrom.toEpochMilliseconds(),
                valid_until = validUntil.toEpochMilliseconds(),
                max_stay_days = maxStayDays?.toLong(),
                multi_entry = if (multiEntry) 1L else 0L,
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
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
    ) {
        withContext(ioDispatcher) {
            queries.updateVisa(
                country_code = countryCode,
                type = type.dbValue,
                scope = scope.dbValue,
                document_number = documentNumber,
                issued_at = issuedAt?.toEpochMilliseconds(),
                valid_from = validFrom.toEpochMilliseconds(),
                valid_until = validUntil.toEpochMilliseconds(),
                max_stay_days = maxStayDays?.toLong(),
                multi_entry = if (multiEntry) 1L else 0L,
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

private fun Visas.toDomain(): Visa = Visa(
    id = id,
    countryCode = country_code,
    type = VisaType.fromDbValue(type),
    scope = VisaScope.fromDbValue(scope),
    documentNumber = document_number,
    issuedAt = issued_at?.let(Instant::fromEpochMilliseconds),
    validFrom = Instant.fromEpochMilliseconds(valid_from),
    validUntil = Instant.fromEpochMilliseconds(valid_until),
    maxStayDays = max_stay_days?.toInt(),
    multiEntry = multi_entry != 0L,
    notes = notes,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
