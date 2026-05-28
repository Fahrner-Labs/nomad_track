package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.fahrnerlabs.nomadtrack.data.database.Country_stays
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

class SqlDelightCountryStayRepository(
    private val database: NomadTrackDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) : CountryStayRepository {

    private val queries get() = database.countryStaysQueries
    private val crossingsQueries get() = database.borderCrossingsQueries

    override fun observeAll(): Flow<List<CountryStay>> =
        queries.selectAll().asFlow().mapToList(ioDispatcher).map { rows ->
            rows.map(Country_stays::toDomain)
        }

    override fun observeCurrent(): Flow<CountryStay?> =
        queries.selectCurrent().asFlow().mapToOneOrNull(ioDispatcher).map { it?.toDomain() }

    override suspend fun getCurrent(): CountryStay? = withContext(ioDispatcher) {
        queries.selectCurrent().executeAsOneOrNull()?.toDomain()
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
        withContext(ioDispatcher) {
            database.transactionWithResult {
                // Delete the stay's entry crossing alongside the stay row.
                // Exit-only crossings created by closeStay aren't tracked back
                // to the stay yet (no FK), so they may stay orphaned after a
                // delete; the orphan-cleanup pass that follows the reads-switch
                // in a later commit will reconcile.
                crossingsQueries.deleteById(id)
                queries.deleteById(id)
            }
        }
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
            // Plan 7 commit 2: every stay insertion also seeds an entry crossing.
            // The crossing's id becomes the stay's id (stay.id == entry_crossing.id),
            // matching the long-term derivation rule so deep links survive when
            // commit 3 switches reads to crossings. from_country is inferred from
            // whichever country the user was in just before this entry — the most
            // recent prior crossing's to_country, or null if none.
            val crossingId = seedEntryCrossing(
                countryCode = countryCode,
                entryAt = entryAt,
                source = source.toCrossingSource(),
            )
            queries.insertStayWithId(
                id = crossingId,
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
            crossingId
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
            val crossingId = seedEntryCrossing(
                countryCode = countryCode,
                entryAt = entryAt,
                source = source.toCrossingSource(),
            )
            queries.insertStayWithId(
                id = crossingId,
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
            crossingId
        }
    }

    /**
     * Inserts an entry crossing for a new stay and returns its id. The id is
     * meant to be reused as the stay's primary key so the two tables stay in
     * lock-step until commit 3 drops country_stays as a source of truth.
     *
     * from_country is looked up from the most recent prior crossing's
     * to_country — that's the country the user is *leaving* to enter this
     * new one. NULL when no prior crossing exists (the very first stay).
     *
     * In commit 2 the crossing is "entry-side only" — departure_at_utc_ms ==
     * arrival_at_utc_ms == the stay's entry timestamp. Real long-haul flights
     * with separate departure/arrival instants will get proper handling in
     * a later commit when the manual-add and onboarding flows offer the user
     * a two-date input.
     */
    private fun seedEntryCrossing(
        countryCode: String,
        entryAt: Instant,
        source: CrossingSource,
    ): Long {
        val entryMs = entryAt.toEpochMilliseconds()
        val fromCountry = crossingsQueries.selectAll().executeAsList()
            .filter { it.departure_at_utc_ms < entryMs }
            .maxByOrNull { it.departure_at_utc_ms }
            ?.to_country_code
        crossingsQueries.insertCrossing(
            departure_at_utc_ms = entryMs,
            arrival_at_utc_ms = entryMs,
            from_country_code = fromCountry,
            to_country_code = countryCode,
            notes = null,
            source = source.dbValue,
            created_at = clock.now().toEpochMilliseconds(),
        )
        return crossingsQueries.lastInsertedId().executeAsOne()
    }

    private fun StaySource.toCrossingSource(): CrossingSource = when (this) {
        StaySource.AUTO -> CrossingSource.AUTO
        StaySource.MANUAL -> CrossingSource.MANUAL
        StaySource.EDITED -> CrossingSource.EDITED
    }

    override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) {
        withContext(ioDispatcher) {
            database.transactionWithResult {
                // Plan 7 commit 3: record an exit-only marker crossing alongside the
                // country_stays update so the derivation engine (commit 4+) reads
                // the closed-stay correctly. to_country_code = NULL means "departed
                // this country with destination unknown" — the next manual or
                // auto-detected crossing will replace this marker's role.
                val stay = queries.selectById(id).executeAsOneOrNull()
                if (stay != null) {
                    val exitMs = exitAt.toEpochMilliseconds()
                    crossingsQueries.insertCrossing(
                        departure_at_utc_ms = exitMs,
                        arrival_at_utc_ms = exitMs,
                        from_country_code = stay.country_code,
                        to_country_code = null,
                        notes = null,
                        source = CrossingSource.MANUAL.dbValue,
                        created_at = clock.now().toEpochMilliseconds(),
                    )
                }
                queries.closeStay(
                    exitEpochMs = exitAt.toEpochMilliseconds(),
                    exitLat = exitLat,
                    exitLng = exitLng,
                    id = id,
                )
            }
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
                // Mirror the change onto the entry crossing (stay.id == entry
                // crossing's id from commit 2). Only the entry-side fields are
                // updated here; exit-side mirroring follows the closeStay path
                // when the user gives the stay an exit_at via this update.
                val entryMs = entryAt.toEpochMilliseconds()
                crossingsQueries.updateCrossing(
                    departureMs = entryMs,
                    arrivalMs = entryMs,
                    fromCountry = existing?.let { lookupFromCountry(it.entry_timestamp, id) },
                    toCountry = countryCode,
                    notes = notes,
                    source = nextSource.toCrossingSource().dbValue,
                    id = id,
                )
            }
        }
    }

    /** Returns the to_country_code of the most recent crossing strictly before
     *  [beforeMs], skipping the row whose id matches [excludingId] (the entry
     *  crossing for the stay being edited — we don't want it to be its own
     *  from_country source). NULL when no such prior crossing exists. */
    private fun lookupFromCountry(beforeMs: Long, excludingId: Long): String? =
        crossingsQueries.selectAll().executeAsList()
            .filter { it.id != excludingId && it.departure_at_utc_ms < beforeMs }
            .maxByOrNull { it.departure_at_utc_ms }
            ?.to_country_code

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
                StayConfidence.VERIFIED -> 4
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
