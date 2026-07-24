package com.fahrnerlabs.nomadtrack.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

/**
 * Regression tests for `selectByCountryAndDateRange` (review §1.13): a
 * single-date evidence row (end NULL) used to reduce the predicate to
 * `start <= :to` — no lower bound — so a January receipt matched a March
 * window for the same country.
 */
class EvidenceDateRangeQueryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: NomadTrackDatabase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NomadTrackDatabase.Schema.create(driver)
        db = NomadTrackDatabase(driver)
    }

    @After
    fun teardown() {
        driver.close()
    }

    @Test
    fun `single-date evidence before the window is excluded`() {
        insertEvidence(country = "DE", startDay = 10L, endDay = null, path = "january.jpg")

        assertEquals(emptyList(), queryPaths(country = "DE", fromDay = 60L, toDay = 90L))
    }

    @Test
    fun `single-date evidence inside the window matches`() {
        insertEvidence(country = "DE", startDay = 70L, endDay = null, path = "march.jpg")

        assertEquals(listOf("march.jpg"), queryPaths(country = "DE", fromDay = 60L, toDay = 90L))
    }

    @Test
    fun `single-date evidence on the window boundaries matches`() {
        insertEvidence(country = "DE", startDay = 60L, endDay = null, path = "from-day.jpg")
        insertEvidence(country = "DE", startDay = 90L, endDay = null, path = "to-day.jpg")

        assertEquals(
            setOf("from-day.jpg", "to-day.jpg"),
            queryPaths(country = "DE", fromDay = 60L, toDay = 90L).toSet(),
        )
    }

    @Test
    fun `ranged evidence overlapping the window matches, disjoint does not`() {
        insertEvidence(country = "DE", startDay = 50L, endDay = 65L, path = "overlaps-start.pdf")
        insertEvidence(country = "DE", startDay = 20L, endDay = 40L, path = "before.pdf")
        insertEvidence(country = "DE", startDay = 95L, endDay = 99L, path = "after.pdf")

        assertEquals(listOf("overlaps-start.pdf"), queryPaths(country = "DE", fromDay = 60L, toDay = 90L))
    }

    @Test
    fun `undated evidence stays relevant across any window`() {
        insertEvidence(country = "DE", startDay = null, endDay = null, path = "legacy.jpg")

        assertEquals(listOf("legacy.jpg"), queryPaths(country = "DE", fromDay = 60L, toDay = 90L))
    }

    private fun insertEvidence(country: String, startDay: Long?, endDay: Long?, path: String) {
        db.evidenceQueries.insertEvidence(
            type = "receipt",
            file_path = path,
            created_at = 0L,
            latitude = null,
            longitude = null,
            geotag_country_code = null,
            start_date_epoch_days = startDay,
            end_date_epoch_days = endDay,
            country_code = country,
            crossing_id = null,
        )
    }

    private fun queryPaths(country: String, fromDay: Long, toDay: Long): List<String> =
        db.evidenceQueries.selectByCountryAndDateRange(
            countryCode = country,
            toEpochDays = toDay,
            fromEpochDays = fromDay,
        ).executeAsList().map { it.file_path }
}
