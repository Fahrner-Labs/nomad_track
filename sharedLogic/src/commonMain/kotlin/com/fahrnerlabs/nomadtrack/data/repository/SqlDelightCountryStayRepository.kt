package com.fahrnerlabs.nomadtrack.data.repository

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.deriveStays
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Plan 7 commit 5: `country_stays` is no longer written to. All stay state
 * lives in `border_crossings`, and reads compute derived stays from there.
 * This class is now a compatibility adapter — every method translates the
 * old "stay-centric" API into crossings operations. The `country_stays`
 * table sticks around as a vestige to avoid breaking the evidence
 * `stay_id` soft reference; the cleanup commit drops it.
 *
 * Notes / confidence on stays are now derived:
 *   - notes: lives on the entry crossing's `notes` field
 *   - confidence: derived from day-score averages (Plan 5)
 *   - source: derived from the entry crossing's source enum
 */
class SqlDelightCountryStayRepository(
    private val database: NomadTrackDatabase,
    private val crossingsRepository: BorderCrossingRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
) : CountryStayRepository {

    private val crossingsQueries get() = database.borderCrossingsQueries
    private val evidenceQueries get() = database.evidenceQueries

    override fun observeAll(): Flow<List<CountryStay>> =
        crossingsRepository.observeAll().map { crossings ->
            deriveStays(crossings, clock.now()).sortedByDescending { it.entryAt }
        }

    override fun observeCurrent(): Flow<CountryStay?> =
        crossingsRepository.observeAll().map { crossings ->
            deriveStays(crossings, clock.now()).firstOrNull { it.exitAt == null }
        }

    override suspend fun getCurrent(): CountryStay? = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now()).firstOrNull { it.exitAt == null }
    }

    override suspend fun getById(id: Long): CountryStay? = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now()).firstOrNull { it.id == id }
    }

    override suspend fun getAll(): List<CountryStay> = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now())
            .sortedByDescending { it.entryAt }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now()).size.toLong()
    }

    override suspend fun deleteAll() {
        withContext(ioDispatcher) {
            database.transactionWithResult {
                crossingsQueries.deleteAll()
                // Drop the legacy table's rows too — they're unused but would
                // otherwise stick around forever and confuse anyone poking at
                // the SQLite file with sqlite3.
                database.countryStaysQueries.deleteAll()
            }
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(ioDispatcher) {
            database.transactionWithResult {
                // FK CASCADE on evidence.stay_id is gone in migration 9, so we
                // explicitly drop the evidence rows whose soft-reference matches.
                evidenceQueries.deleteByStay(id)
                crossingsQueries.deleteById(id)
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
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence  // derived from day scores
        @Suppress("UNUSED_PARAMETER") val unusedEntryLat = entryLat      // dropped with stays
        @Suppress("UNUSED_PARAMETER") val unusedEntryLng = entryLng
        database.transactionWithResult {
            insertEntryCrossing(
                countryCode = countryCode,
                entryAt = entryAt,
                source = source.toCrossingSource(),
            )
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
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence
        @Suppress("UNUSED_PARAMETER") val unusedEntryLat = entryLat
        @Suppress("UNUSED_PARAMETER") val unusedEntryLng = entryLng
        @Suppress("UNUSED_PARAMETER") val unusedExitLat = exitLat
        @Suppress("UNUSED_PARAMETER") val unusedExitLng = exitLng
        database.transactionWithResult {
            val entryId = insertEntryCrossing(
                countryCode = countryCode,
                entryAt = entryAt,
                source = source.toCrossingSource(),
            )
            // Closing a stay manually emits an exit-only crossing (to_country
            // = null, "destination unknown"). The next entry crossing — if/when
            // it arrives — supersedes this marker's role.
            crossingsQueries.insertCrossing(
                departure_at_utc_ms = exitAt.toEpochMilliseconds(),
                arrival_at_utc_ms = exitAt.toEpochMilliseconds(),
                from_country_code = countryCode,
                to_country_code = null,
                notes = null,
                source = source.toCrossingSource().dbValue,
                created_at = clock.now().toEpochMilliseconds(),
            )
            entryId
        }
    }

    override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) {
        @Suppress("UNUSED_PARAMETER") val unusedLat = exitLat
        @Suppress("UNUSED_PARAMETER") val unusedLng = exitLng
        withContext(ioDispatcher) {
            database.transaction {
                val entry = crossingsQueries.selectById(id).executeAsOneOrNull()
                    ?: return@transaction
                val country = entry.to_country_code ?: return@transaction
                val exitMs = exitAt.toEpochMilliseconds()
                crossingsQueries.insertCrossing(
                    departure_at_utc_ms = exitMs,
                    arrival_at_utc_ms = exitMs,
                    from_country_code = country,
                    to_country_code = null,
                    notes = null,
                    source = CrossingSource.MANUAL.dbValue,
                    created_at = clock.now().toEpochMilliseconds(),
                )
            }
        }
    }

    override suspend fun updateConfidence(id: Long, confidence: StayConfidence) {
        // No-op: derived stay confidence comes from day-score averages (Plan 5)
        // and ignores any stored value. Kept on the interface for now so the
        // call sites don't need to change in this commit; the interface will
        // be trimmed in a follow-up.
        @Suppress("UNUSED_PARAMETER") val unusedId = id
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence
    }

    override suspend fun updateStay(
        id: Long,
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        confidence: StayConfidence,
        notes: String?,
    ) {
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence
        withContext(ioDispatcher) {
            database.transaction {
                val entry = crossingsQueries.selectById(id).executeAsOneOrNull() ?: return@transaction
                val entryMs = entryAt.toEpochMilliseconds()
                val priorSource = CrossingSource.fromDbValue(entry.source)
                val nextSource = promoteSourceForEdit(priorSource).toCrossingSourceFromStaySource()
                crossingsQueries.updateCrossing(
                    departureMs = entryMs,
                    arrivalMs = entryMs,
                    fromCountry = lookupFromCountry(entryMs, excludingId = id),
                    toCountry = countryCode,
                    notes = notes,
                    source = nextSource.dbValue,
                    id = id,
                )
                // If the user added/changed an exit date on this stay, we treat
                // it as a fresh closeStay — drop existing exit-only markers that
                // were tied to this stay's previous exit and emit a new one.
                exitAt?.let { _ ->
                    val newExitMs = exitAt.toEpochMilliseconds()
                    // Find existing exit-only markers from this country between
                    // entry and the next entry-crossing; remove them and emit
                    // the new one. We don't know the "old exit" precisely, so
                    // we just clear markers in the range entry..next-entry.
                    val nextEntryMs = crossingsQueries.selectAll().executeAsList()
                        .filter { it.id != id && it.to_country_code != null && it.departure_at_utc_ms > entryMs }
                        .minByOrNull { it.departure_at_utc_ms }
                        ?.departure_at_utc_ms ?: Long.MAX_VALUE
                    crossingsQueries.selectAll().executeAsList()
                        .filter { c ->
                            c.id != id &&
                                c.to_country_code == null &&
                                c.from_country_code == countryCode &&
                                c.departure_at_utc_ms in entryMs..nextEntryMs
                        }
                        .forEach { crossingsQueries.deleteById(it.id) }
                    crossingsQueries.insertCrossing(
                        departure_at_utc_ms = newExitMs,
                        arrival_at_utc_ms = newExitMs,
                        from_country_code = countryCode,
                        to_country_code = null,
                        notes = null,
                        source = nextSource.dbValue,
                        created_at = clock.now().toEpochMilliseconds(),
                    )
                }
            }
        }
    }

    override suspend fun splitStay(id: Long, atInstant: Instant): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            val original = crossingsQueries.selectById(id).executeAsOneOrNull()
                ?: error("Entry crossing for stay $id not found")
            val country = original.to_country_code
                ?: error("Cannot split a stay whose entry crossing has no destination country")
            val splitMs = atInstant.toEpochMilliseconds()
            require(splitMs > original.arrival_at_utc_ms) {
                "Split instant must be after the stay's entry"
            }
            val createdMs = clock.now().toEpochMilliseconds()
            val priorSource = CrossingSource.fromDbValue(original.source)
            val nextSource = promoteSourceForEdit(priorSource).toCrossingSourceFromStaySource()
            // Exit-only marker closes the original stay at the split instant.
            crossingsQueries.insertCrossing(
                departure_at_utc_ms = splitMs,
                arrival_at_utc_ms = splitMs,
                from_country_code = country,
                to_country_code = null,
                notes = null,
                source = nextSource.dbValue,
                created_at = createdMs,
            )
            // New entry crossing opens the second half. Its id becomes the
            // second-half stay's derived id.
            crossingsQueries.insertCrossing(
                departure_at_utc_ms = splitMs,
                arrival_at_utc_ms = splitMs,
                from_country_code = null,
                to_country_code = country,
                notes = null,
                source = nextSource.dbValue,
                created_at = createdMs,
            )
            crossingsQueries.lastInsertedId().executeAsOne()
        }
    }

    override suspend fun mergeStays(firstId: Long, secondId: Long): Long = withContext(ioDispatcher) {
        database.transactionWithResult {
            val a = crossingsQueries.selectById(firstId).executeAsOneOrNull()
                ?: error("Entry crossing for stay $firstId not found")
            val b = crossingsQueries.selectById(secondId).executeAsOneOrNull()
                ?: error("Entry crossing for stay $secondId not found")
            val aCountry = a.to_country_code ?: error("Cannot merge: stay $firstId has no country")
            val bCountry = b.to_country_code ?: error("Cannot merge: stay $secondId has no country")
            require(aCountry == bCountry) { "Cannot merge stays from different countries" }

            val (earlier, later) = if (a.departure_at_utc_ms <= b.departure_at_utc_ms) a to b else b to a
            val mergedNotes = listOfNotNull(earlier.notes, later.notes)
                .filter { it.isNotBlank() }
                .joinToString("\n---\n")
                .ifBlank { null }
            val mergedSource = mergeCrossingSources(earlier.source, later.source)

            crossingsQueries.updateCrossing(
                departureMs = earlier.departure_at_utc_ms,
                arrivalMs = earlier.arrival_at_utc_ms,
                fromCountry = earlier.from_country_code,
                toCountry = aCountry,
                notes = mergedNotes,
                source = mergedSource,
                id = earlier.id,
            )
            evidenceQueries.reparentEvidence(toStayId = earlier.id, fromStayId = later.id)
            // Wipe the later entry crossing and any exit-only markers that sat
            // in the gap between them — they would otherwise read in derivation
            // as a spurious mid-stay close.
            crossingsQueries.selectAll().executeAsList()
                .filter { c ->
                    c.id != earlier.id &&
                        (c.id == later.id ||
                            (c.to_country_code == null &&
                                c.departure_at_utc_ms in earlier.departure_at_utc_ms..later.departure_at_utc_ms))
                }
                .forEach { crossingsQueries.deleteById(it.id) }

            earlier.id
        }
    }

    private fun insertEntryCrossing(
        countryCode: String,
        entryAt: Instant,
        source: CrossingSource,
    ): Long {
        val entryMs = entryAt.toEpochMilliseconds()
        val fromCountry = lookupFromCountry(entryMs, excludingId = -1L)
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

    private fun lookupFromCountry(beforeMs: Long, excludingId: Long): String? =
        crossingsQueries.selectAll().executeAsList()
            .filter { it.id != excludingId && it.departure_at_utc_ms < beforeMs }
            .maxByOrNull { it.departure_at_utc_ms }
            ?.to_country_code

    private fun promoteSourceForEdit(current: CrossingSource): CrossingSource = when (current) {
        CrossingSource.AUTO, CrossingSource.BASELINE -> CrossingSource.EDITED
        CrossingSource.MANUAL -> CrossingSource.MANUAL
        CrossingSource.EDITED -> CrossingSource.EDITED
    }

    private fun mergeCrossingSources(aDb: String, bDb: String): String {
        val a = CrossingSource.fromDbValue(aDb)
        val b = CrossingSource.fromDbValue(bDb)
        return when {
            a == CrossingSource.MANUAL || b == CrossingSource.MANUAL -> CrossingSource.MANUAL.dbValue
            else -> CrossingSource.EDITED.dbValue
        }
    }

    private fun StaySource.toCrossingSource(): CrossingSource = when (this) {
        StaySource.AUTO -> CrossingSource.AUTO
        StaySource.MANUAL -> CrossingSource.MANUAL
        StaySource.EDITED -> CrossingSource.EDITED
    }

    private fun CrossingSource.toCrossingSourceFromStaySource(): CrossingSource = this
}
