package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import kotlinx.coroutines.Dispatchers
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

    // ---- helpers ----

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
        )
        return db.borderCrossingsQueries.lastInsertedId().executeAsOne()
    }

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
}
