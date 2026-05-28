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
        )
        db.locationPingsQueries.insertPing(
            timestamp = BERLIN_TIMESTAMP_MS + ONE_HOUR_MS,
            latitude = BERLIN_LAT,
            longitude = BERLIN_LNG,
            accuracy_meters = null,
            country_code = "DE",
            source = "gps",
            is_mock = 0L,
        )

        val ungeocoded = db.locationPingsQueries
            .selectWithoutCountryCode(max = 10L)
            .executeAsList()

        assertEquals(1, ungeocoded.size)
        assertNull(ungeocoded.single().country_code)
    }

    @Test
    fun `opens a stay then closes it`() {
        db.countryStaysQueries.insertStay(
            country_code = "DE",
            entry_timestamp = BERLIN_TIMESTAMP_MS,
            exit_timestamp = null,
            entry_lat = BERLIN_LAT,
            entry_lng = BERLIN_LNG,
            exit_lat = null,
            exit_lng = null,
            confidence = "high",
            notes = null,
            source = "auto",
        )

        val open = db.countryStaysQueries.selectCurrent().executeAsOneOrNull()
        assertNotNull(open)
        assertEquals("DE", open.country_code)
        assertNull(open.exit_timestamp)

        val stayId = db.countryStaysQueries.lastInsertedId().executeAsOne()
        db.countryStaysQueries.closeStay(
            exitEpochMs = BERLIN_TIMESTAMP_MS + ONE_DAY_MS,
            exitLat = BERLIN_LAT + 0.1,
            exitLng = BERLIN_LNG + 0.1,
            id = stayId,
        )

        val closed = db.countryStaysQueries.selectById(stayId).executeAsOne()
        assertEquals(BERLIN_TIMESTAMP_MS + ONE_DAY_MS, closed.exit_timestamp)
        assertNull(db.countryStaysQueries.selectCurrent().executeAsOneOrNull())
    }

    private companion object {
        const val BERLIN_TIMESTAMP_MS = 1_700_000_000_000L
        const val BERLIN_LAT = 52.520008
        const val BERLIN_LNG = 13.404954
        const val ONE_HOUR_MS = 3_600_000L
        const val ONE_DAY_MS = 86_400_000L
    }
}
