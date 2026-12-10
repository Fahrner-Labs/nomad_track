package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.data.database.Planned_trips as PlannedTripRow
import com.fahrnerlabs.nomadtrack.data.database.Planned_trip_evidence as PlannedTripEvidenceRow

class SqlDelightPlannedTripRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) : PlannedTripRepository {

    private val trips get() = database.plannedTripsQueries
    private val evidence get() = database.plannedTripEvidenceQueries

    override fun observeAll(): Flow<List<PlannedTrip>> =
        trips.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(PlannedTripRow::toDomain)
        }

    override suspend fun getAll(): List<PlannedTrip> = withContext(ioDispatcher) {
        trips.selectAll().executeAsList().map(PlannedTripRow::toDomain)
    }

    override suspend fun getById(id: Long): PlannedTrip? = withContext(ioDispatcher) {
        trips.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun insert(
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
        createdAt: Instant?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            trips.insertTrip(
                country_code = countryCode,
                start_date_epoch_days = startDate.toEpochDays().toLong(),
                end_date_epoch_days = endDate.toEpochDays().toLong(),
                status = status.dbValue,
                notes = notes,
                created_at = (createdAt ?: clock.now()).toEpochMilliseconds(),
            )
            trips.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun update(
        id: Long,
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
    ) {
        withContext(ioDispatcher) {
            trips.updateTrip(
                country_code = countryCode,
                start_date_epoch_days = startDate.toEpochDays().toLong(),
                end_date_epoch_days = endDate.toEpochDays().toLong(),
                status = status.dbValue,
                notes = notes,
                id = id,
            )
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(ioDispatcher) { trips.deleteById(id) }
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { trips.deleteAll() }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        trips.countAll().executeAsOne()
    }

    override fun observeEvidence(tripId: Long): Flow<List<PlannedTripEvidence>> =
        evidence.selectByTrip(tripId).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(PlannedTripEvidenceRow::toDomain)
        }

    override suspend fun getAllEvidence(): List<PlannedTripEvidence> = withContext(ioDispatcher) {
        evidence.selectAll().executeAsList().map(PlannedTripEvidenceRow::toDomain)
    }

    override suspend fun getEvidenceById(id: Long): PlannedTripEvidence? = withContext(ioDispatcher) {
        evidence.selectAll().executeAsList().firstOrNull { it.id == id }?.toDomain()
    }

    override suspend fun insertEvidence(
        tripId: Long,
        type: EvidenceType,
        filePath: String,
        createdAt: Instant?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            evidence.insertEvidence(
                planned_trip_id = tripId,
                type = type.dbValue,
                file_path = filePath,
                created_at = (createdAt ?: clock.now()).toEpochMilliseconds(),
            )
            evidence.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun deleteEvidenceById(id: Long) {
        withContext(ioDispatcher) { evidence.deleteById(id) }
    }

    override suspend fun deleteAllEvidence() {
        withContext(ioDispatcher) { evidence.deleteAll() }
    }
}

private fun PlannedTripRow.toDomain(): PlannedTrip = PlannedTrip(
    id = id,
    countryCode = country_code,
    startDate = LocalDate.fromEpochDays(start_date_epoch_days.toInt()),
    endDate = LocalDate.fromEpochDays(end_date_epoch_days.toInt()),
    status = PlannedTripStatus.fromDbValue(status),
    notes = notes,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)

private fun PlannedTripEvidenceRow.toDomain(): PlannedTripEvidence = PlannedTripEvidence(
    id = id,
    plannedTripId = planned_trip_id,
    type = EvidenceType.fromDbValue(type),
    filePath = file_path,
    createdAt = Instant.fromEpochMilliseconds(created_at),
)
