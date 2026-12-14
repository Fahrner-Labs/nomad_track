package com.fahrnerlabs.nomadtrack.data.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SchemaSmokeTest {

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
    fun `inserts and counts location ping`() {
        db.locationPingsQueries.insertPing(
            timestamp = BERLIN_TIMESTAMP_MS,
            latitude = BERLIN_LAT,
            longitude = BERLIN_LNG,
            accuracy_meters = 15.0,
            country_code = "DE",
            source = "gps",
            is_mock = 0L,
            tz = null,
        )

        val count = db.locationPingsQueries.countAll().executeAsOne()
        assertEquals(1L, count)
    }

    @Test
    fun `selectWithoutCountryCode returns only ungeocoded rows`() {
        db.locationPingsQueries.insertPing(
            timestamp = BERLIN_TIMESTAMP_MS,
            latitude = BERLIN_LAT,
            longitude = BERLIN_LNG,
            accuracy_meters = null,
            country_code = null,
            source = "gps",
            is_mock = 0L,
            tz = null,
        )
        db.locationPingsQueries.insertPing(
            timestamp = BERLIN_TIMESTAMP_MS + ONE_HOUR_MS,
            latitude = BERLIN_LAT,
            longitude = BERLIN_LNG,
            accuracy_meters = null,
            country_code = "DE",
            source = "gps",
            is_mock = 0L,
            tz = null,
        )

        val ungeocoded = db.locationPingsQueries
            .selectWithoutCountryCode(max = 10L)
            .executeAsList()

        assertEquals(1, ungeocoded.size)
        assertNull(ungeocoded.single().country_code)
    }

    @Test
    fun `crossings open a stay and an exit-only marker closes it`() {
        // Plan 7 commit 7: country_stays is gone. Stays are derived from
        // border_crossings, so this test exercises the schema by inserting
        // an entry crossing + an exit-only marker and checking they
        // round-trip.
        db.borderCrossingsQueries.insertCrossing(
            departure_at_utc_ms = BERLIN_TIMESTAMP_MS,
            arrival_at_utc_ms = BERLIN_TIMESTAMP_MS,
            from_country_code = null,
            to_country_code = "DE",
            notes = null,
            source = "baseline",
            created_at = BERLIN_TIMESTAMP_MS,
            tz = null,
            previous_entry_at_utc_ms = null,
            previous_exit_at_utc_ms = null,
        )
        val entryId = db.borderCrossingsQueries.lastInsertedId().executeAsOne()

        db.borderCrossingsQueries.insertCrossing(
            departure_at_utc_ms = BERLIN_TIMESTAMP_MS + ONE_DAY_MS,
            arrival_at_utc_ms = BERLIN_TIMESTAMP_MS + ONE_DAY_MS,
            from_country_code = "DE",
            to_country_code = null,
            notes = null,
            source = "manual",
            created_at = BERLIN_TIMESTAMP_MS + ONE_DAY_MS,
            tz = null,
            previous_entry_at_utc_ms = null,
            previous_exit_at_utc_ms = null,
        )

        val all = db.borderCrossingsQueries.selectAll().executeAsList()
        assertEquals(2, all.size)
        assertEquals("DE", all[0].to_country_code)
        assertNull(all[1].to_country_code, "exit-only marker has no destination")
        assertEquals(entryId, all[0].id)
    }

    private companion object {
        const val BERLIN_TIMESTAMP_MS = 1_700_000_000_000L
        const val BERLIN_LAT = 52.520008
        const val BERLIN_LNG = 13.404954
        const val ONE_HOUR_MS = 3_600_000L
        const val ONE_DAY_MS = 86_400_000L
    }
}
