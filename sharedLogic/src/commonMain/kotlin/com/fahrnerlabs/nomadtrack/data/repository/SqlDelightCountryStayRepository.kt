package com.fahrnerlabs.nomadtrack.data.repository

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.StayChangeListener
import com.fahrnerlabs.nomadtrack.domain.usecase.StayMutation
import com.fahrnerlabs.nomadtrack.domain.usecase.deriveStays
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Plan 7 commit 7: `country_stays` is now gone from the schema. This class
 * is a compatibility adapter — every method on the old stay-centric API
 * translates into operations on `border_crossings`. Derived stays come
 * from [deriveStays] over the crossings list.
 *
 * Notes / confidence on stays are derived:
 *   - notes: lives on the entry crossing's `notes` field
 *   - confidence: derived from day-score averages (Plan 5)
 *   - source: derived from the entry crossing's source enum
 */
class SqlDelightCountryStayRepository(
    private val database: NomadTrackDatabase,
    private val crossingsRepository: BorderCrossingRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.System,
    // Capture-time zone stamp for crossings this repository creates (§1.10).
    // Provider, not value: singletons must not freeze the zone (see scanners).
    private val timeZone: () -> kotlinx.datetime.TimeZone = kotlinx.datetime.TimeZone.Companion::currentSystemDefault,
    // Host for the shared derivation below; this repository is a process-wide
    // singleton, so the scope lives as long as the process.
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val stayChangeListener: StayChangeListener = StayChangeListener {},
) : CountryStayRepository {

    private val crossingsQueries get() = database.borderCrossingsQueries
    private val evidenceQueries get() = database.evidenceQueries

    /**
     * One derivation shared by every observer (§3.6): previously each of the
     * 7+ ViewModel subscriptions re-ran [deriveStays] over a full crossings
     * read on every DB change. The replay cache is dropped 5 s after the last
     * subscriber leaves so a stale "now" never survives long.
     */
    private val derivedStays: Flow<List<CountryStay>> =
        crossingsRepository.observeAll()
            .map { crossings -> deriveStays(crossings, clock.now()) }
            .shareIn(appScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000), replay = 1)

    /**
     * Re-points crossing-attached evidence at [newCrossingId] before its old
     * crossing row is deleted. With foreign keys enforced, deleting a crossing
     * cascade-deletes any evidence still anchored to it — user-attached proof
     * must never die as a side effect of a stay edit.
     */
    private fun reanchorEvidence(oldCrossingId: Long, newCrossingId: Long) {
        evidenceQueries.reanchorCrossing(newCrossingId = newCrossingId, oldCrossingId = oldCrossingId)
    }

    /**
     * Releases crossing-attached evidence to (country, date) anchoring when its
     * crossing is deleted with no meaningful survivor. The evidence stays visible
     * through the stay's day-anchored evidence list.
     */
    private fun releaseEvidenceToCountry(oldCrossingId: Long, countryCode: String?) {
        evidenceQueries.releaseCrossingToCountry(countryCode = countryCode, oldCrossingId = oldCrossingId)
    }

    private fun mergeNotes(a: String?, b: String?): String? =
        listOfNotNull(a, b)
            .filter { it.isNotBlank() }
            .joinToString("\n---\n")
            .ifBlank { null }

    override fun observeAll(): Flow<List<CountryStay>> =
        derivedStays.map { stays -> stays.sortedByDescending { it.entryAt } }

    override fun observeCurrent(): Flow<CountryStay?> =
        derivedStays.map { stays -> stays.firstOrNull { it.exitAt == null } }

    override suspend fun getCurrent(): CountryStay? = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now())
            .firstOrNull { it.exitAt == null }
    }

    override suspend fun getById(id: Long): CountryStay? = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now())
            .firstOrNull { it.id == id }
    }

    override suspend fun getAll(): List<CountryStay> = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now())
            .sortedByDescending { it.entryAt }
    }

    override suspend fun count(): Long = withContext(ioDispatcher) {
        deriveStays(crossingsRepository.getAll(), clock.now()).size.toLong()
    }

    internal fun countInTransaction(): Long =
        deriveStays(
            crossingsQueries.selectAll().executeAsList().map(
                com.fahrnerlabs.nomadtrack.data.database.Border_crossings::toDomain,
            ),
            clock.now(),
        ).size.toLong()

    override suspend fun deleteAll() {
        withContext(ioDispatcher) { crossingsQueries.deleteAll() }
        stayChangeListener.onStaysChanged()
    }

    override suspend fun deleteById(id: Long) {
        // Plan 7 commit 7: evidence is anchored by (country, date) — deleting
        // a stay no longer cascades its evidence away because the same
        // evidence might attribute to other stays in the same country at
        // adjacent dates. The entry crossing for this stay goes; evidence
        // re-attributes naturally via the derivation engine.
        withContext(ioDispatcher) { crossingsQueries.deleteById(id) }
        stayChangeListener.onStaysChanged()
    }

    override suspend fun insertOpenStay(
        countryCode: String,
        entryAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        confidence: StayConfidence,
        source: StaySource,
        notes: String?,
    ): Long = withContext(ioDispatcher) {
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence  // derived from day scores
        @Suppress("UNUSED_PARAMETER") val unusedEntryLat = entryLat      // dropped with stays
        @Suppress("UNUSED_PARAMETER") val unusedEntryLng = entryLng
        database.transactionWithResult {
            insertOpenStayInTransaction(countryCode, entryAt, source, notes)
        }.also { stayChangeListener.onStaysChanged() }
    }

    internal fun insertOpenStayInTransaction(
        countryCode: String,
        entryAt: Instant,
        source: StaySource,
        notes: String?,
    ): Long {
        val id = insertEntryCrossing(
            countryCode = countryCode,
            entryAt = entryAt,
            source = source.toCrossingSource(),
            notes = notes,
        )
        reconcileAdjacentCrossings()
        return id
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
        notes: String?,
    ): Long = withContext(ioDispatcher) {
        @Suppress("UNUSED_PARAMETER") val unusedConfidence = confidence
        @Suppress("UNUSED_PARAMETER") val unusedEntryLat = entryLat
        @Suppress("UNUSED_PARAMETER") val unusedEntryLng = entryLng
        @Suppress("UNUSED_PARAMETER") val unusedExitLat = exitLat
        @Suppress("UNUSED_PARAMETER") val unusedExitLng = exitLng
        database.transactionWithResult {
            insertClosedStayInTransaction(countryCode, entryAt, exitAt, source, notes)
        }.also { stayChangeListener.onStaysChanged() }
    }

    internal fun insertClosedStayInTransaction(
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant,
        source: StaySource,
        notes: String?,
    ): Long {
        val entryId = insertEntryCrossing(
            countryCode = countryCode,
            entryAt = entryAt,
            notes = notes,
            source = source.toCrossingSource(),
        )
        // Closing a stay manually emits an exit-only crossing (to_country
        // = null, "destination unknown"). The next entry crossing — if/when
        // it arrives — supersedes this marker's role.
        insertExitMarker(countryCode, exitAt, source.toCrossingSource())
        reconcileAdjacentCrossings()
        return entryId
    }

    override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?) {
        @Suppress("UNUSED_PARAMETER") val unusedLat = exitLat
        @Suppress("UNUSED_PARAMETER") val unusedLng = exitLng
        withContext(ioDispatcher) {
            database.transaction {
                val entry = crossingsQueries.selectById(id).executeAsOneOrNull()
                    ?: return@transaction
                val country = entry.to_country_code ?: return@transaction
                insertExitMarker(country, exitAt, CrossingSource.MANUAL)
                reconcileAdjacentCrossings()
            }
        }
        stayChangeListener.onStaysChanged()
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
            val currentStay = deriveStays(
                crossings = crossingsRepository.getAll(),
                now = clock.now(),
            ).firstOrNull { it.id == id }
            database.transaction {
                val entry = crossingsQueries.selectById(id).executeAsOneOrNull()
                if (entry != null) {
                    val entryMs = entryAt.toEpochMilliseconds()
                    val priorSource = CrossingSource.fromDbValue(entry.source)
                    val nextSource = promoteSourceForEdit(priorSource).toCrossingSourceFromStaySource()
                    // The entry crossing's departure is the PREVIOUS stay's exit (and any
                    // gap to arrival is in-transit time). Editing this stay must not move
                    // it — collapsing departure to the new arrival would retroactively
                    // extend the previous stay and erase transit days. Only clamp it down
                    // when the user moved the entry to before the recorded departure.
                    crossingsQueries.updateCrossing(
                        departureMs = minOf(entry.departure_at_utc_ms, entryMs),
                        arrivalMs = entryMs,
                        fromCountry = lookupFromCountry(entryMs, excludingId = id),
                        toCountry = countryCode,
                        notes = notes,
                        source = nextSource.dbValue,
                        id = id,
                    )
                    // Drop existing exit-only markers that closed this stay — we
                    // either replace them (new exit date given) or remove them
                    // entirely (toggled back to "still here"). Without this,
                    // re-opening a previously-closed stay leaves an orphan marker
                    // that makes derivation still see it as closed.
                    val nextEntryMs = crossingsQueries.selectAll().executeAsList()
                        .filter { it.id != id && it.to_country_code != null && it.departure_at_utc_ms > entryMs }
                        .minByOrNull { it.departure_at_utc_ms }
                        ?.departure_at_utc_ms ?: Long.MAX_VALUE
                    val staleMarkers = crossingsQueries.selectAll().executeAsList()
                        .filter { c ->
                            c.id != id &&
                                c.to_country_code == null &&
                                c.from_country_code == countryCode &&
                                c.departure_at_utc_ms in entryMs..nextEntryMs
                        }
                    // Evidence attached to the old exit marker(s) must survive: when the
                    // exit merely moves, re-anchor it onto the replacement marker; when
                    // the stay is re-opened, release it to (country, date) anchoring.
                    if (exitAt != null) {
                        crossingsQueries.insertCrossing(
                            departure_at_utc_ms = exitAt.toEpochMilliseconds(),
                            arrival_at_utc_ms = exitAt.toEpochMilliseconds(),
                            from_country_code = countryCode,
                            to_country_code = null,
                            notes = null,
                            source = nextSource.dbValue,
                            created_at = clock.now().toEpochMilliseconds(),
                            tz = timeZone().id,
                            previous_entry_at_utc_ms = null,
                            previous_exit_at_utc_ms = null,
                        )
                        val newMarkerId = crossingsQueries.lastInsertedId().executeAsOne()
                        staleMarkers.forEach { reanchorEvidence(oldCrossingId = it.id, newCrossingId = newMarkerId) }
                    } else {
                        staleMarkers.forEach { releaseEvidenceToCountry(it.id, countryCode) }
                    }
                    staleMarkers.forEach { crossingsQueries.deleteById(it.id) }
                    if (currentStay != null) {
                        val previousEntry = if (entryAt != currentStay.entryAt) {
                            currentStay.entryAt.toEpochMilliseconds()
                        } else {
                            entry.previous_entry_at_utc_ms
                        }
                        val previousExit = if (exitAt != currentStay.exitAt) {
                            currentStay.exitAt?.toEpochMilliseconds()
                        } else {
                            entry.previous_exit_at_utc_ms
                        }
                        crossingsQueries.updatePreviousEditDates(
                            previousEntryMs = previousEntry,
                            previousExitMs = previousExit,
                            id = id,
                        )
                    }
                    reconcileAdjacentCrossings()
                }
            }
        }
        stayChangeListener.onStaysChanged()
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
            // Enforce the upper bound of the interface contract: the derived exit is
            // the next crossing's departure (same convention as deriveStays). Without
            // this, splitting past a closed stay's exit injects an exit marker and an
            // entry crossing into the FOLLOWING stay, truncating it with a phantom
            // second half of this one.
            val derivedExitMs = crossingsQueries.selectAll().executeAsList()
                .filter { it.id != original.id && it.departure_at_utc_ms > original.arrival_at_utc_ms }
                .minOfOrNull { it.departure_at_utc_ms }
            require(derivedExitMs == null || splitMs < derivedExitMs) {
                "Split instant must be before the stay's exit"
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
                tz = timeZone().id,
                previous_entry_at_utc_ms = null,
                previous_exit_at_utc_ms = null,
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
                tz = timeZone().id,
                previous_entry_at_utc_ms = null,
                previous_exit_at_utc_ms = null,
            )
            crossingsQueries.lastInsertedId().executeAsOne()
        }.also { stayChangeListener.onStaysChanged() }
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
            // Refuse to merge across another stay: any entry crossing strictly
            // between the two would survive the cleanup below, and derivation
            // would then hand the merged period to that intermediate country —
            // silently moving presence days between countries.
            val hasIntermediateEntry = crossingsQueries.selectAll().executeAsList().any { c ->
                c.id != earlier.id && c.id != later.id &&
                    c.to_country_code != null &&
                    c.departure_at_utc_ms > earlier.departure_at_utc_ms &&
                    c.departure_at_utc_ms < later.departure_at_utc_ms
            }
            require(!hasIntermediateEntry) {
                "Cannot merge stays with another stay between them"
            }
            val mergedNotes = mergeNotes(earlier.notes, later.notes)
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
            // Plan 7 commit 7: evidence is anchored by (country, date), not
            // by stayId, so merging stays no longer requires moving evidence
            // rows around — the derivation engine re-attributes them to the
            // surviving stay automatically.
            // Wipe the later entry crossing and any exit-only markers that sat
            // in the gap between them — they would otherwise read in derivation
            // as a spurious mid-stay close. Crossing-attached evidence must not
            // die with them: the absorbed entry's evidence moves to the surviving
            // entry crossing; mid-gap markers' evidence is released to
            // (country, date) anchoring inside the merged stay.
            crossingsQueries.selectAll().executeAsList()
                .filter { c ->
                    c.id != earlier.id &&
                        (c.id == later.id ||
                            (c.to_country_code == null &&
                                c.departure_at_utc_ms in earlier.departure_at_utc_ms..later.departure_at_utc_ms))
                }
                .forEach { doomed ->
                    if (doomed.id == later.id) {
                        reanchorEvidence(oldCrossingId = doomed.id, newCrossingId = earlier.id)
                    } else {
                        releaseEvidenceToCountry(doomed.id, aCountry)
                    }
                    crossingsQueries.deleteById(doomed.id)
                }

            earlier.id
        }.also { stayChangeListener.onStaysChanged() }
    }

    /**
     * Applies a detector pass atomically (§1.11): all mutations of one
     * [com.fahrnerlabs.nomadtrack.domain.usecase.detectStays] result land in a
     * single transaction, so a crash between a CloseStay and its paired
     * OpenStay can't leave the tracker with no open stay. Per-mutation source
     * stamping matches the individual methods ([closeStay] marks its exit
     * marker MANUAL; detector inserts are AUTO).
     */
    override suspend fun applyMutations(mutations: List<StayMutation>) {
        if (mutations.isEmpty()) return
        withContext(ioDispatcher) {
            database.transaction {
                for (mutation in mutations) when (mutation) {
                    is StayMutation.CloseStay -> {
                        val country = crossingsQueries.selectById(mutation.stayId)
                            .executeAsOneOrNull()?.to_country_code
                        if (country != null) {
                            insertExitMarker(country, mutation.exitAt, CrossingSource.MANUAL)
                        }
                    }
                    is StayMutation.OpenStay -> insertEntryCrossing(
                        countryCode = mutation.countryCode,
                        entryAt = mutation.entryAt,
                        source = CrossingSource.AUTO,
                    )
                    is StayMutation.InsertClosedStay -> {
                        insertEntryCrossing(
                            countryCode = mutation.countryCode,
                            entryAt = mutation.entryAt,
                            source = CrossingSource.AUTO,
                        )
                        insertExitMarker(mutation.countryCode, mutation.exitAt, CrossingSource.AUTO)
                    }
                }
                reconcileAdjacentCrossings()
            }
        }
    }

    private fun insertExitMarker(countryCode: String, exitAt: Instant, source: CrossingSource) {
        val exitMs = exitAt.toEpochMilliseconds()
        crossingsQueries.insertCrossing(
            departure_at_utc_ms = exitMs,
            arrival_at_utc_ms = exitMs,
            from_country_code = countryCode,
            to_country_code = null,
            notes = null,
            source = source.dbValue,
            created_at = clock.now().toEpochMilliseconds(),
            tz = timeZone().id,
            previous_entry_at_utc_ms = null,
            previous_exit_at_utc_ms = null,
        )
    }

    private fun insertEntryCrossing(
        countryCode: String,
        entryAt: Instant,
        source: CrossingSource,
        notes: String? = null,
    ): Long {
        val entryMs = entryAt.toEpochMilliseconds()
        val fromCountry = lookupFromCountry(entryMs, excludingId = -1L)
        crossingsQueries.insertCrossing(
            departure_at_utc_ms = entryMs,
            arrival_at_utc_ms = entryMs,
            from_country_code = fromCountry,
            to_country_code = countryCode,
            notes = notes,
            source = source.dbValue,
            created_at = clock.now().toEpochMilliseconds(),
            tz = timeZone().id,
            previous_entry_at_utc_ms = null,
            previous_exit_at_utc_ms = null,
        )
        return crossingsQueries.lastInsertedId().executeAsOne()
    }

    /**
     * Collapses adjacent half-crossings — an exit-only marker (`to=null`)
     * followed by an orphan entry (`from=null`) — that fall on the same UTC
     * day or consecutive UTC days. These are the two sides of one logical
     * border event recorded separately (e.g. inserting an older stay just
     * before an existing one).
     *
     * Two outcomes:
     *  - Same country (e.g. VN→VN): the user didn't really leave; delete
     *    both halves so the prior entry crossing represents one continuous
     *    stay.
     *  - Different countries (e.g. DE→VN): combine into the entry crossing,
     *    carrying the earlier departure time and the from-country onto it,
     *    then drop the exit marker.
     *
     * Same-day same-country pairs are preserved — that pattern is what
     * [splitStay] emits, and we don't want to silently undo explicit splits.
     */
    private fun reconcileAdjacentCrossings() {
        var changed = true
        while (changed) {
            changed = false
            val all = crossingsQueries.selectAll().executeAsList()
                .sortedBy { it.departure_at_utc_ms }
            for (i in 0 until all.size - 1) {
                val c1 = all[i]
                val c2 = all[i + 1]
                if (c1.to_country_code != null) continue
                if (c2.from_country_code != null) continue
                if (c2.to_country_code == null) continue

                val date1 = Instant.fromEpochMilliseconds(c1.departure_at_utc_ms)
                    .toLocalDateTime(TimeZone.UTC).date
                val date2 = Instant.fromEpochMilliseconds(c2.departure_at_utc_ms)
                    .toLocalDateTime(TimeZone.UTC).date
                val daysDiff = date1.daysUntil(date2)
                if (daysDiff !in 0..1) continue

                val fromCountry = c1.from_country_code
                val toCountry = c2.to_country_code
                val sameCountry = fromCountry == toCountry

                if (sameCountry && daysDiff == 0) continue

                if (sameCountry) {
                    // The rejoined stay has no crossing at this point anymore, so
                    // evidence attached to either half is released to (country, date)
                    // anchoring — it pertains to days inside the continuous stay.
                    releaseEvidenceToCountry(c1.id, toCountry)
                    releaseEvidenceToCountry(c2.id, toCountry)
                    crossingsQueries.deleteById(c1.id)
                    crossingsQueries.deleteById(c2.id)
                } else {
                    // c2 IS the same physical crossing, coalesced — carry c1's
                    // evidence and notes onto it before c1 is deleted.
                    reanchorEvidence(oldCrossingId = c1.id, newCrossingId = c2.id)
                    crossingsQueries.updateCrossing(
                        departureMs = c1.departure_at_utc_ms,
                        arrivalMs = c2.arrival_at_utc_ms,
                        fromCountry = fromCountry,
                        toCountry = toCountry,
                        notes = mergeNotes(c1.notes, c2.notes),
                        source = mergeCrossingSources(c1.source, c2.source),
                        id = c2.id,
                    )
                    crossingsQueries.deleteById(c1.id)
                }
                changed = true
                break
            }
        }
    }

    private fun lookupFromCountry(beforeMs: Long, excludingId: Long): String? =
        // Targeted query (§3.5): the selectAll + maxBy version made every stay
        // insert O(crossings) — O(N²) across a pre-v4 backup restore.
        crossingsQueries.latestCrossingBefore(beforeMs = beforeMs, excludingId = excludingId)
            .executeAsOneOrNull()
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
