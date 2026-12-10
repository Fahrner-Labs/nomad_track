package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.Location_pings
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class SqlDelightLocationPingRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LocationPingRepository {

    private val queries get() = database.locationPingsQueries

    override fun observeRecent(limit: Long): Flow<List<LocationPing>> =
        queries.selectRecent(max = limit).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(Location_pings::toDomain)
        }

    override fun observeSince(from: Instant): Flow<List<LocationPing>> =
        queries.selectSince(fromEpochMs = from.toEpochMilliseconds())
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Location_pings::toDomain) }

    override fun observeInRange(from: Instant, to: Instant): Flow<List<LocationPing>> =
        queries.selectInRange(
            fromEpochMs = from.toEpochMilliseconds(),
            toEpochMs = to.toEpochMilliseconds(),
        )
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(Location_pings::toDomain) }

    override suspend fun getAll(): List<LocationPing> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(Location_pings::toDomain)
    }

    override suspend fun getSince(from: Instant): List<LocationPing> = withContext(ioDispatcher) {
        queries.selectSince(fromEpochMs = from.toEpochMilliseconds())
            .executeAsList()
            .map(Location_pings::toDomain)
    }

    override suspend fun getInRange(from: Instant, to: Instant): List<LocationPing> =
        withContext(ioDispatcher) {
            queries.selectInRange(
                fromEpochMs = from.toEpochMilliseconds(),
                toEpochMs = to.toEpochMilliseconds(),
            ).executeAsList().map(Location_pings::toDomain)
        }

    override suspend fun insert(
        timestamp: Instant,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double?,
        countryCode: String?,
        source: PingSource,
        isMock: Boolean,
        tz: String?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertPing(
                timestamp = timestamp.toEpochMilliseconds(),
                latitude = latitude,
                longitude = longitude,
                accuracy_meters = accuracyMeters,
                country_code = countryCode,
                source = source.dbValue,
                is_mock = if (isMock) 1L else 0L,
                tz = tz,
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun insertAll(pings: List<LocationPing>) {
        if (pings.isEmpty()) return
        // One transaction for the whole batch (§3.5): per-row transactions made a
        // backup restore one fsync per ping — minutes for a real ping history.
        withContext(ioDispatcher) {
            database.transaction {
                for (p in pings) {
                    queries.insertPing(
                        timestamp = p.timestamp.toEpochMilliseconds(),
                        latitude = p.latitude,
                        longitude = p.longitude,
                        accuracy_meters = p.accuracyMeters,
                        country_code = p.countryCode,
                        source = p.source.dbValue,
                        is_mock = if (p.isMock) 1L else 0L,
                        tz = p.tz,
                    )
                }
            }
        }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        queries.countAll().executeAsOne()
    }

    override suspend fun earliestPingAt(): Instant? = withContext(ioDispatcher) {
        queries.selectOldestTimestamp().executeAsOneOrNull()?.MIN
            ?.let(Instant::fromEpochMilliseconds)
    }

    override suspend fun getBefore(cutoff: Instant): List<LocationPing> = withContext(ioDispatcher) {
        queries.selectBefore(cutoffEpochMs = cutoff.toEpochMilliseconds())
            .executeAsList()
            .map(Location_pings::toDomain)
    }

    override suspend fun deleteByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        withContext(ioDispatcher) {
            database.transaction {
                // Chunked to stay under SQLite's bound-variable limit.
                ids.chunked(500).forEach { chunk -> queries.deleteByIds(chunk) }
            }
        }
    }

    override suspend fun deleteOlderThan(cutoff: Instant) {
        withContext(ioDispatcher) {
            queries.deleteOlderThan(cutoffEpochMs = cutoff.toEpochMilliseconds())
        }
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { queries.deleteAll() }
    }
}

private fun Location_pings.toDomain(): LocationPing = LocationPing(
    id = id,
    timestamp = Instant.fromEpochMilliseconds(timestamp),
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = accuracy_meters,
    countryCode = country_code,
    source = PingSource.fromDbValue(source),
    isMock = is_mock != 0L,
    tz = tz,
)
