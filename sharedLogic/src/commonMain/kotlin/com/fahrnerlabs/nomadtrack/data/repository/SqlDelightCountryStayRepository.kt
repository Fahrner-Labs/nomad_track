package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.fahrnerlabs.nomadtrack.data.database.Country_stays
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class SqlDelightCountryStayRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CountryStayRepository {

    private val queries get() = database.countryStaysQueries

    override fun observeAll(): Flow<List<CountryStay>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(Country_stays::toDomain)
        }

    override fun observeCurrent(): Flow<CountryStay?> =
        queries.selectCurrent().asFlow().mapToOneOrNull(ioDispatcher).map { it?.toDomain() }

    override suspend fun getCurrent(): CountryStay? = withContext(ioDispatcher) {
        queries.selectCurrent().executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getCurrentAuto(): CountryStay? = withContext(ioDispatcher) {
        queries.selectCurrentAuto().executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getById(id: Long): CountryStay? = withContext(ioDispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun getAll(): List<CountryStay> = withContext(ioDispatcher) {
        queries.selectAll().executeAsList().map(Country_stays::toDomain)
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        queries.countAll().executeAsOne()
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { queries.deleteAll() }
    }

    override suspend fun deleteById(id: Long) {
        withContext(ioDispatcher) { queries.deleteById(id) }
    }

    override suspend fun insertOpenStay(
        countryCode: String,
        entryAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        confidence: StayConfidence,
        source: StaySource,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertStay(
                country_code = countryCode,
                entry_timestamp = entryAt.toEpochMilliseconds(),
                exit_timestamp = null,
                entry_lat = entryLat,
                entry_lng = entryLng,
                exit_lat = null,
                exit_lng = null,
                confidence = confidence.dbValue,
                notes = null,
                source = source.dbValue,
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun insertClosedStay(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        exitLat: Double?,
        exitLng: Double?,
        confidence: StayConfidence,
        source: StaySource,
    ): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            queries.insertStay(
                country_code = countryCode,
                entry_timestamp = entryAt.toEpochMilliseconds(),
                exit_timestamp = exitAt.toEpochMilliseconds(),
                entry_lat = entryLat,
                entry_lng = entryLng,
                exit_lat = exitLat,
                exit_lng = exitLng,
                confidence = confidence.dbValue,
                notes = null,
                source = source.dbValue,
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) {
        withContext(ioDispatcher) {
            queries.closeStay(
                exitEpochMs = exitAt.toEpochMilliseconds(),
                exitLat = exitLat,
                exitLng = exitLng,
                id = id,
            )
        }
    }

    override suspend fun updateConfidence(id: Long, confidence: StayConfidence) {
        withContext(ioDispatcher) {
            queries.updateConfidence(confidence = confidence.dbValue, id = id)
        }
    }

    override suspend fun updateStay(
        id: Long,
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        confidence: StayConfidence,
        notes: String?,
    ) {
        withContext(ioDispatcher) {
            database.transactionWithResult {
                val existing = queries.selectById(id).executeAsOneOrNull()
                val nextSource = promoteSourceForEdit(existing?.source?.let(StaySource::fromDbValue))
                queries.updateStay(
                    countryCode = countryCode,
                    entryEpochMs = entryAt.toEpochMilliseconds(),
                    exitEpochMs = exitAt?.toEpochMilliseconds(),
                    confidence = confidence.dbValue,
                    notes = notes,
                    source = nextSource.dbValue,
                    id = id,
                )
            }
        }
    }

    override suspend fun splitStay(id: Long, atInstant: Instant): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            val original = queries.selectById(id).executeAsOneOrNull()
                ?: error("Stay $id not found")
            val splitMs = atInstant.toEpochMilliseconds()
            require(splitMs > original.entry_timestamp) {
                "Split instant must be after the stay's entry"
            }
            original.exit_timestamp?.let { exitMs ->
                require(splitMs < exitMs) { "Split instant must be before the stay's exit" }
            }
            val nextSource = promoteSourceForEdit(StaySource.fromDbValue(original.source))
            queries.applySplitToOriginal(
                exitEpochMs = splitMs,
                source = nextSource.dbValue,
                id = id,
            )
            queries.insertStay(
                country_code = original.country_code,
                entry_timestamp = splitMs,
                exit_timestamp = original.exit_timestamp,
                entry_lat = null,
                entry_lng = null,
                exit_lat = original.exit_lat,
                exit_lng = original.exit_lng,
                confidence = original.confidence,
                notes = null,
                source = nextSource.dbValue,
            )
            queries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun mergeStays(firstId: Long, secondId: Long): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            val a = queries.selectById(firstId).executeAsOneOrNull()
                ?: error("Stay $firstId not found")
            val b = queries.selectById(secondId).executeAsOneOrNull()
                ?: error("Stay $secondId not found")
            require(a.country_code == b.country_code) {
                "Cannot merge stays from different countries"
            }
            val (earlier, later) = if (a.entry_timestamp <= b.entry_timestamp) a to b else b to a

            val mergedSource = when {
                StaySource.fromDbValue(earlier.source) == StaySource.MANUAL ||
                    StaySource.fromDbValue(later.source) == StaySource.MANUAL -> StaySource.MANUAL
                else -> StaySource.EDITED
            }
            val mergedConfidence = maxConfidence(
                StayConfidence.fromDbValue(earlier.confidence),
                StayConfidence.fromDbValue(later.confidence),
            )
            val mergedNotes = listOfNotNull(earlier.notes, later.notes)
                .filter { it.isNotBlank() }
                .joinToString("\n---\n")
                .ifBlank { null }

            queries.updateStay(
                countryCode = earlier.country_code,
                entryEpochMs = earlier.entry_timestamp,
                exitEpochMs = later.exit_timestamp,
                confidence = mergedConfidence.dbValue,
                notes = mergedNotes,
                source = mergedSource.dbValue,
                id = earlier.id,
            )
            database.evidenceQueries.reparentEvidence(
                toStayId = earlier.id,
                fromStayId = later.id,
            )
            queries.deleteById(later.id)
            earlier.id
        }
    }

    private fun promoteSourceForEdit(current: StaySource?): StaySource = when (current) {
        StaySource.AUTO -> StaySource.EDITED
        StaySource.MANUAL -> StaySource.MANUAL
        StaySource.EDITED -> StaySource.EDITED
        null -> StaySource.EDITED
    }

    private fun maxConfidence(a: StayConfidence, b: StayConfidence): StayConfidence {
        val rank: (StayConfidence) -> Int = {
            when (it) {
                StayConfidence.HIGH -> 3
                StayConfidence.MEDIUM -> 2
                StayConfidence.LOW -> 1
            }
        }
        return if (rank(a) >= rank(b)) a else b
    }
}

private fun Country_stays.toDomain(): CountryStay = CountryStay(
    id = id,
    countryCode = country_code,
    entryAt = Instant.fromEpochMilliseconds(entry_timestamp),
    exitAt = exit_timestamp?.let(Instant::fromEpochMilliseconds),
    entryLat = entry_lat,
    entryLng = entry_lng,
    exitLat = exit_lat,
    exitLng = exit_lng,
    confidence = StayConfidence.fromDbValue(confidence),
    notes = notes,
    source = StaySource.fromDbValue(source),
)
