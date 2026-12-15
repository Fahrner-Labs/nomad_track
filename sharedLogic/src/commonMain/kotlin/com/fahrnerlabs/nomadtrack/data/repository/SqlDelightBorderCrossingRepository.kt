package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.Border_crossings
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.BorderCrossing
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class SqlDelightBorderCrossingRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BorderCrossingRepository {

    private val queries get() = database.borderCrossingsQueries

    override fun observeAll(): Flow<List<BorderCrossing>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(Border_crossings::toDomain)
        }

    override suspend fun getAll(): List<BorderCrossing> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(Border_crossings::toDomain)
    }

    override suspend fun getById(id: Long): BorderCrossing? = withContext(ioDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun insert(
        departureAt: Instant,
        arrivalAt: Instant,
        fromCountryCode: String?,
        toCountryCode: String?,
        notes: String?,
        source: CrossingSource,
        createdAt: Instant,
        tz: String?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertCrossing(
                departure_at_utc_ms = departureAt.toEpochMilliseconds(),
                arrival_at_utc_ms = arrivalAt.toEpochMilliseconds(),
                from_country_code = fromCountryCode,
                to_country_code = toCountryCode,
                notes = notes,
                source = source.dbValue,
                created_at = createdAt.toEpochMilliseconds(),
                tz = tz,
                previous_entry_at_utc_ms = null,
                previous_exit_at_utc_ms = null,
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun insertAll(crossings: List<BorderCrossing>): List<Long> {
        if (crossings.isEmpty()) return emptyList()
        return withContext(ioDispatcher) {
            database.transactionWithResult {
                crossings.map { c ->
                    queries.insertCrossing(
                        departure_at_utc_ms = c.departureAt.toEpochMilliseconds(),
                        arrival_at_utc_ms = c.arrivalAt.toEpochMilliseconds(),
                        from_country_code = c.fromCountryCode,
                        to_country_code = c.toCountryCode,
                        notes = c.notes,
                        source = c.source.dbValue,
                        created_at = c.createdAt.toEpochMilliseconds(),
                        tz = c.tz,
                        previous_entry_at_utc_ms = c.previousEntryAt?.toEpochMilliseconds(),
                        previous_exit_at_utc_ms = c.previousExitAt?.toEpochMilliseconds(),
                    )
                    queries.lastInsertedId().executeAsOne()
                }
            }
        }
    }

    override suspend fun update(
        id: Long,
        departureAt: Instant,
        arrivalAt: Instant,
        fromCountryCode: String?,
        toCountryCode: String?,
        notes: String?,
        source: CrossingSource,
    ) {
        withContext(ioDispatcher) {
            queries.updateCrossing(
                departureMs = departureAt.toEpochMilliseconds(),
                arrivalMs = arrivalAt.toEpochMilliseconds(),
                fromCountry = fromCountryCode,
                toCountry = toCountryCode,
                notes = notes,
                source = source.dbValue,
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

internal fun Border_crossings.toDomain(): BorderCrossing = BorderCrossing(
    id = id,
    departureAt = Instant.fromEpochMilliseconds(departure_at_utc_ms),
    arrivalAt = Instant.fromEpochMilliseconds(arrival_at_utc_ms),
    fromCountryCode = from_country_code,
    toCountryCode = to_country_code,
    notes = notes,
    source = CrossingSource.fromDbValue(source),
    createdAt = Instant.fromEpochMilliseconds(created_at),
    tz = tz,
    previousEntryAt = previous_entry_at_utc_ms?.let(Instant::fromEpochMilliseconds),
    previousExitAt = previous_exit_at_utc_ms?.let(Instant::fromEpochMilliseconds),
)
