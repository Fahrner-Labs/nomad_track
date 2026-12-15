package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.repository.StayChangeListener
import com.fahrnerlabs.nomadtrack.domain.usecase.StayMutation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Regression tests for the crossing-backed stay mutations (review §1.1, §1.2,
 * §1.12) against a real in-memory database, since the corruption modes all live
 * in how the SQL layer rewrites the crossings list.
 *
 * Day numbering: `day(n)` = n days after an arbitrary epoch, so scenarios read
 * as calendar offsets.
 */
class SqlDelightCountryStayRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: NomadTrackDatabase
    private lateinit var repo: SqlDelightCountryStayRepository

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(365))
    }

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // Match production (both driver factories enable FK enforcement): without
        // this, ON DELETE CASCADE never fires and the evidence-preservation tests
        // below would pass even if re-anchoring were removed.
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        NomadTrackDatabase.Schema.create(driver)
        db = NomadTrackDatabase(driver)
        repo = SqlDelightCountryStayRepository(
            database = db,
            crossingsRepository = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.Unconfined,
            clock = fixedClock,
        )
    }

    @After
    fun teardown() {
        driver.close()
    }

    // ---- mergeStays (§1.1) ----

    @Test
    fun `mergeStays refuses when another country's stay sits between`() = runBlocking {
        val de1 = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = "FR")
        val de2 = insertCrossing(dep = day(32), from = "FR", to = "DE")
        insertCrossing(dep = day(41), from = "DE", to = null) // exit marker for DE2

        assertFailsWith<IllegalArgumentException> { repo.mergeStays(de1, de2) }

        // FR stay untouched: still derived with its own period.
        val stays = repo.getAll().sortedBy { it.entryAt }
        assertEquals(listOf("DE", "FR", "DE"), stays.map { it.countryCode })
    }

    @Test
    fun `mergeStays merges adjacent same-country stays across a gap`() = runBlocking {
        val de1 = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(5), from = "DE", to = null) // close DE1
        val de2 = insertCrossing(dep = day(20), to = "DE")
        insertCrossing(dep = day(25), from = "DE", to = null) // close DE2

        val survivorId = repo.mergeStays(de1, de2)

        assertEquals(de1, survivorId)
        val stays = repo.getAll()
        assertEquals(1, stays.size)
        val merged = stays.single()
        assertEquals("DE", merged.countryCode)
        assertEquals(day(1), merged.entryAt.toEpochMilliseconds())
        assertEquals(day(25), merged.exitAt?.toEpochMilliseconds())
    }

    // ---- updateStay (§1.2) ----

    @Test
    fun `updateStay notes-only edit preserves the entry crossing's departure`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        // DE -> TH with 2 transit days: departs day 10, arrives day 12.
        val th = insertCrossing(dep = day(10), arr = day(12), from = "DE", to = "TH")

        repo.updateStay(
            id = th,
            countryCode = "TH",
            entryAt = Instant.fromEpochMilliseconds(day(12)), // unchanged
            exitAt = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = "visa run",
        )

        val crossing = db.borderCrossingsQueries.selectById(th).executeAsOne()
        assertEquals(day(10), crossing.departure_at_utc_ms, "departure (= DE's exit) must not move")
        assertEquals(day(12), crossing.arrival_at_utc_ms)
        assertEquals("visa run", crossing.notes)

        // DE's derived exit is still the crossing's departure — no stolen transit days.
        val de = repo.getAll().first { it.countryCode == "DE" }
        assertEquals(day(10), de.exitAt?.toEpochMilliseconds())
    }

    @Test
    fun `updateStay keeps departure when entry moves later`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        val th = insertCrossing(dep = day(10), arr = day(12), from = "DE", to = "TH")

        repo.updateStay(
            id = th,
            countryCode = "TH",
            entryAt = Instant.fromEpochMilliseconds(day(14)), // arrived later than recorded
            exitAt = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val crossing = db.borderCrossingsQueries.selectById(th).executeAsOne()
        assertEquals(day(10), crossing.departure_at_utc_ms)
        assertEquals(day(14), crossing.arrival_at_utc_ms)
    }

    @Test
    fun `updateStay clamps departure down when entry moves before it`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        val th = insertCrossing(dep = day(10), arr = day(12), from = "DE", to = "TH")

        repo.updateStay(
            id = th,
            countryCode = "TH",
            entryAt = Instant.fromEpochMilliseconds(day(8)), // before the recorded departure
            exitAt = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val crossing = db.borderCrossingsQueries.selectById(th).executeAsOne()
        assertEquals(day(8), crossing.departure_at_utc_ms, "departure > arrival would be invalid")
        assertEquals(day(8), crossing.arrival_at_utc_ms)
    }

    @Test
    fun updateStayKeepsPreviousExitDateForEditedStay() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = null)

        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val stay = repo.getAll().single()
        assertEquals(day(1), stay.entryAt.toEpochMilliseconds())
        assertEquals(day(15), stay.exitAt?.toEpochMilliseconds())
        assertEquals(null, stay.previousEntryAt)
        assertEquals(day(10), stay.previousExitAt?.toEpochMilliseconds())

        // A later notes-only save must not erase the old value still shown next to the new one.
        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = "hotel receipt",
        )
        assertEquals(day(10), repo.getAll().single().previousExitAt?.toEpochMilliseconds())
    }

    @Test
    fun updateStayKeepsPreviousEntryDateForEditedStay() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")

        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(3)),
            exitAt = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val stay = repo.getAll().single()
        assertEquals(day(3), stay.entryAt.toEpochMilliseconds())
        assertEquals(day(1), stay.previousEntryAt?.toEpochMilliseconds())
        assertEquals(null, stay.previousExitAt)
    }

    @Test
    fun updateStayPersistsPreviousEntryAndExitDatesAcrossRestart() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = null)

        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(2)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = StayConfidence.HIGH,
            notes = null,
        )

        val restarted = SqlDelightCountryStayRepository(
            database = db,
            crossingsRepository = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.Unconfined,
            clock = fixedClock,
        )
        val stay = restarted.getAll().single()
        assertEquals(day(2), stay.entryAt.toEpochMilliseconds())
        assertEquals(day(15), stay.exitAt?.toEpochMilliseconds())
        assertEquals(day(1), stay.previousEntryAt?.toEpochMilliseconds())
        assertEquals(day(10), stay.previousExitAt?.toEpochMilliseconds())
    }

    @Test
    fun updateStayKeepsOnlyTheValueBeforeTheLastEdit() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = null)

        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = StayConfidence.HIGH,
            notes = null,
        )
        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(20)),
            confidence = StayConfidence.HIGH,
            notes = null,
        )

        assertEquals(day(15), repo.getAll().single().previousExitAt?.toEpochMilliseconds())
    }

    @Test
    fun updateStayOnMissingStayIsNoOpAndRecordsNoPreviousDate() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = null)
        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = StayConfidence.HIGH,
            notes = null,
        )
        val before = repo.getAll().single()

        repo.updateStay(
            id = 9_999,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(2)),
            exitAt = Instant.fromEpochMilliseconds(day(20)),
            confidence = StayConfidence.HIGH,
            notes = null,
        )

        val after = repo.getAll().single()
        assertEquals(before, after)
        assertEquals(day(10), after.previousExitAt?.toEpochMilliseconds())
    }

    // ---- splitStay (§1.12) ----

    @Test
    fun `splitStay rejects an instant after the stay's exit`() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = "FR") // DE exits day 10

        assertFailsWith<IllegalArgumentException> {
            repo.splitStay(de, Instant.fromEpochMilliseconds(day(20)))
        }

        // FR stay untouched.
        val stays = repo.getAll().sortedBy { it.entryAt }
        assertEquals(listOf("DE", "FR"), stays.map { it.countryCode })
    }

    @Test
    fun `splitStay splits inside the stay's range`() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(10), from = "DE", to = "FR")

        val secondHalfId = repo.splitStay(de, Instant.fromEpochMilliseconds(day(5)))

        val stays = repo.getAll().sortedBy { it.entryAt }
        assertEquals(listOf("DE", "DE", "FR"), stays.map { it.countryCode })
        assertEquals(day(5), stays[0].exitAt?.toEpochMilliseconds())
        assertEquals(day(5), stays[1].entryAt.toEpochMilliseconds())
        assertEquals(secondHalfId, stays[1].id)
    }

    // ---- evidence preservation across crossing rewrites (audit H2) ----
    // FK enforcement is ON in these tests: any crossing delete without prior
    // re-anchoring/releasing cascade-deletes the attached evidence row.

    @Test
    fun `reconcile cross-country collapse re-anchors the exit marker's evidence`() = runBlocking {
        // Stage the half-crossing pair reconcile targets: an exit marker (to=null)
        // directly followed by an ORPHAN entry (from=null) on the same UTC day.
        insertCrossing(dep = day(1), to = "DE")
        val marker = insertCrossing(dep = day(10), from = "DE", to = null)
        val frEntry = insertCrossing(dep = day(10), from = null, to = "FR")
        val evidenceId = insertEvidence(crossingId = marker)

        // Any repository mutation runs the reconcile pass; use an unrelated insert.
        repo.insertOpenStay(
            countryCode = "GB",
            entryAt = Instant.fromEpochMilliseconds(day(300)),
            entryLat = null,
            entryLng = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
        )

        val crossings = db.borderCrossingsQueries.selectAll().executeAsList()
        assertEquals(null, crossings.find { it.id == marker }, "exit marker absorbed by the collapse")
        val evidence = db.evidenceQueries.selectAll().executeAsList().single { it.id == evidenceId }
        assertEquals(frEntry, evidence.crossing_id, "evidence must move to the surviving crossing")
    }

    @Test
    fun `reconcile same-country rejoin releases evidence to country anchoring`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        val marker = insertCrossing(dep = day(10), from = "DE", to = null)
        val evidenceId = insertEvidence(crossingId = marker)

        // Next-day same-country re-entry: reconcile deletes both halves (rejoin).
        repo.insertOpenStay(
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(11)),
            entryLat = null,
            entryLng = null,
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
        )

        val evidence = db.evidenceQueries.selectAll().executeAsList().single { it.id == evidenceId }
        assertEquals(null, evidence.crossing_id, "crossing anchor is gone")
        assertEquals("DE", evidence.country_code, "released evidence keeps the stay's country")
    }

    @Test
    fun `updateStay moving the exit re-anchors marker evidence onto the new marker`() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")
        val oldMarker = insertCrossing(dep = day(10), from = "DE", to = null)
        val evidenceId = insertEvidence(crossingId = oldMarker)

        repo.updateStay(
            id = de,
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            exitAt = Instant.fromEpochMilliseconds(day(15)),
            confidence = com.fahrnerlabs.nomadtrack.domain.model.StayConfidence.HIGH,
            notes = null,
        )

        val newMarker = db.borderCrossingsQueries.selectAll().executeAsList()
            .single { it.to_country_code == null }
        assertEquals(day(15), newMarker.departure_at_utc_ms)
        val evidence = db.evidenceQueries.selectAll().executeAsList().single { it.id == evidenceId }
        assertEquals(newMarker.id, evidence.crossing_id, "evidence must follow the moved exit")
    }

    // ---- helpers ----

    private fun insertEvidence(crossingId: Long): Long {
        db.evidenceQueries.insertEvidence(
            type = "photo",
            file_path = "evidence/test.jpg",
            created_at = 0L,
            latitude = null,
            longitude = null,
            geotag_country_code = null,
            start_date_epoch_days = null,
            end_date_epoch_days = null,
            country_code = null,
            crossing_id = crossingId,
        )
        return db.evidenceQueries.lastInsertedId().executeAsOne()
    }

    // ---- applyMutations (§1.11) ----

    @Test
    fun `applyMutations applies a close-open transition like the sequential path`() = runBlocking {
        val de = insertCrossing(dep = day(1), to = "DE")

        repo.applyMutations(
            listOf(
                StayMutation.CloseStay(
                    stayId = de,
                    exitAt = Instant.fromEpochMilliseconds(day(10)),
                    exitLat = null,
                    exitLng = null,
                ),
                StayMutation.OpenStay(
                    countryCode = "FR",
                    entryAt = Instant.fromEpochMilliseconds(day(10)),
                    entryLat = null,
                    entryLng = null,
                    confidence = StayConfidence.HIGH,
                ),
            ),
        )

        val stays = repo.getAll().sortedBy { it.entryAt }
        assertEquals(listOf("DE", "FR"), stays.map { it.countryCode })
        assertEquals(day(10), stays[0].exitAt?.toEpochMilliseconds())
        assertEquals(null, stays[1].exitAt)
        // From-country inference (targeted latestCrossingBefore query) picked
        // up the DE entry for the new FR crossing.
        val frEntry = db.borderCrossingsQueries.selectById(stays[1].id).executeAsOne()
        assertEquals("DE", frEntry.from_country_code)
    }

    @Test
    fun `applyMutations inserts a closed stay with both boundary crossings`() = runBlocking {
        repo.applyMutations(
            listOf(
                StayMutation.InsertClosedStay(
                    countryCode = "AT",
                    entryAt = Instant.fromEpochMilliseconds(day(3)),
                    exitAt = Instant.fromEpochMilliseconds(day(6)),
                    entryLat = null,
                    entryLng = null,
                    exitLat = null,
                    exitLng = null,
                    confidence = StayConfidence.MEDIUM,
                ),
            ),
        )

        val stays = repo.getAll()
        assertEquals(1, stays.size)
        assertEquals("AT", stays[0].countryCode)
        assertEquals(day(3), stays[0].entryAt.toEpochMilliseconds())
        assertEquals(day(6), stays[0].exitAt?.toEpochMilliseconds())
    }

    @Test
    fun `applyMutations with an empty list is a no-op`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        repo.applyMutations(emptyList())
        assertEquals(1, repo.count())
    }

    @Test
    fun insertOpenStayAndDeleteByIdNotifyStayChangeListener() = runBlocking {
        var changes = 0
        val observed = SqlDelightCountryStayRepository(
            database = db,
            crossingsRepository = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.Unconfined,
            clock = fixedClock,
            stayChangeListener = StayChangeListener { changes++ },
        )
        val id = observed.insertOpenStay(
            countryCode = "DE",
            entryAt = Instant.fromEpochMilliseconds(day(1)),
            entryLat = null,
            entryLng = null,
            confidence = StayConfidence.HIGH,
            source = com.fahrnerlabs.nomadtrack.domain.model.StaySource.MANUAL,
            notes = null,
        )
        assertEquals(1, changes)

        observed.deleteById(id)
        assertEquals(2, changes)
    }

    @Test
    fun applyMutationsDoesNotNotifyStayChangeListener() = runBlocking {
        var changes = 0
        val observed = SqlDelightCountryStayRepository(
            database = db,
            crossingsRepository = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined),
            ioDispatcher = Dispatchers.Unconfined,
            clock = fixedClock,
            stayChangeListener = StayChangeListener { changes++ },
        )
        observed.applyMutations(
            listOf(
                StayMutation.OpenStay(
                    countryCode = "DE",
                    entryAt = Instant.fromEpochMilliseconds(day(1)),
                    entryLat = null,
                    entryLng = null,
                    confidence = StayConfidence.HIGH,
                ),
            ),
        )
        assertEquals(0, changes)
    }

    // ---- shared derived flow (§3.6) ----

    @Test
    fun `observeAll and observeCurrent serve from the shared derivation`() = runBlocking {
        insertCrossing(dep = day(1), to = "DE")
        insertCrossing(dep = day(5), from = "DE", to = "FR")

        val all = repo.observeAll().first()
        assertEquals(listOf("FR", "DE"), all.map { it.countryCode })
        assertEquals("FR", repo.observeCurrent().first()?.countryCode)
    }

    private fun insertCrossing(
        dep: Long,
        arr: Long = dep,
        from: String? = null,
        to: String?,
    ): Long {
        db.borderCrossingsQueries.insertCrossing(
            departure_at_utc_ms = dep,
            arrival_at_utc_ms = arr,
            from_country_code = from,
            to_country_code = to,
            notes = null,
            source = "manual",
            created_at = dep,
            tz = null,
            previous_entry_at_utc_ms = null,
            previous_exit_at_utc_ms = null,
        )
        return db.borderCrossingsQueries.lastInsertedId().executeAsOne()
    }

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
}
