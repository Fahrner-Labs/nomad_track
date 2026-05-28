package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import com.fahrnerlabs.nomadtrack.data.database.Evidence as EvidenceRow

class SqlDelightEvidenceRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : EvidenceRepository {

    private val queries get() = database.evidenceQueries

    override fun observeForStay(stayId: Long): Flow<List<Evidence>> =
        queries.selectByStay(stayId).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(EvidenceRow::toDomain)
        }

    override fun observeForCountryWindow(
        country: String,
        fromAt: Instant,
        toAt: Instant,
    ): Flow<List<Evidence>> {
        val tz = TimeZone.currentSystemDefault()
        val fromDay = fromAt.toLocalDateTime(tz).date.toEpochDays().toLong()
        val toDay = toAt.toLocalDateTime(tz).date.toEpochDays().toLong()
        return queries.selectByCountryAndDateRange(
            countryCode = country,
            toEpochDays = toDay,
            fromEpochDays = fromDay,
        ).asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(EvidenceRow::toDomain)
        }
    }

    override fun observeAll(): Flow<List<Evidence>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(EvidenceRow::toDomain)
        }

    override suspend fun getForStay(stayId: Long): List<Evidence> = withContext(ioDispatcher) {
        queries.selectByStay(stayId).executeAsList().map(EvidenceRow::toDomain)
    }

    override suspend fun getAll(): List<Evidence> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(EvidenceRow::toDomain)
    }

    override suspend fun insert(
        stayId: Long?,
        type: EvidenceType,
        filePath: String,
        createdAt: Instant,
        latitude: Double?,
        longitude: Double?,
        geotagCountryCode: String?,
        startDate: LocalDate?,
        endDate: LocalDate?,
        countryCode: String?,
        crossingId: Long?,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertEvidence(
                stay_id = stayId,
                type = type.dbValue,
                file_path = filePath,
                created_at = createdAt.toEpochMilliseconds(),
                latitude = latitude,
                longitude = longitude,
                geotag_country_code = geotagCountryCode,
                start_date_epoch_days = startDate?.toEpochDays(),
                end_date_epoch_days = endDate?.toEpochDays(),
                country_code = countryCode,
                crossing_id = crossingId,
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

    override suspend fun reparent(fromStayId: Long, toStayId: Long) {
        withContext(ioDispatcher) {
            queries.reparentEvidence(toStayId = toStayId, fromStayId = fromStayId)
        }
    }
}

private fun EvidenceRow.toDomain(): Evidence = Evidence(
    id = id,
    stayId = stay_id,
    type = EvidenceType.fromDbValue(type),
    filePath = file_path,
    createdAt = Instant.fromEpochMilliseconds(created_at),
    latitude = latitude,
    longitude = longitude,
    geotagCountryCode = geotag_country_code,
    startDate = start_date_epoch_days?.let(LocalDate::fromEpochDays),
    endDate = end_date_epoch_days?.let(LocalDate::fromEpochDays),
    countryCode = country_code,
    crossingId = crossing_id,
)
