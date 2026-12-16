package com.fahrnerlabs.nomadtrack.debug.scenario

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPingChainRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.model.deriveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.isSchengenExempt
import com.fahrnerlabs.nomadtrack.domain.usecase.ClearAllData
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentState
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitKind
import com.fahrnerlabs.nomadtrack.domain.usecase.NoSchengenForecastReason
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_COUNTRIES
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_FORECAST_HORIZON_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.SCHENGEN_THRESHOLD_DAYS
import com.fahrnerlabs.nomadtrack.domain.usecase.SchengenForecast
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusCheck
import com.fahrnerlabs.nomadtrack.domain.usecase.StatusLevel
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayCandidate
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitInputs
import com.fahrnerlabs.nomadtrack.domain.usecase.TodayLimitKind
import com.fahrnerlabs.nomadtrack.domain.usecase.TripProjection
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaStatus
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentsInput
import com.fahrnerlabs.nomadtrack.domain.usecase.buildTodayCandidates
import com.fahrnerlabs.nomadtrack.domain.usecase.buildVisasDocuments
import com.fahrnerlabs.nomadtrack.domain.usecase.calculateSchengenDays
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
import com.fahrnerlabs.nomadtrack.domain.usecase.countRecordedDays
import com.fahrnerlabs.nomadtrack.domain.usecase.forecastSchengenLimit
import com.fahrnerlabs.nomadtrack.domain.usecase.inclusiveStayDays
import com.fahrnerlabs.nomadtrack.domain.usecase.selectTodayHero
import com.fahrnerlabs.nomadtrack.domain.usecase.selectTripLoudElement
import com.fahrnerlabs.nomadtrack.domain.usecase.simulateTrips
import com.fahrnerlabs.nomadtrack.domain.usecase.statusLevel
import com.fahrnerlabs.nomadtrack.ui.model.DebugScenario
import com.fahrnerlabs.nomadtrack.ui.model.OverviewSampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class ScenarioSeedingTest {

    private lateinit var context: Context
    private lateinit var database: InMemoryDatabase
    private lateinit var state: DebugScenarioState
    private lateinit var clock: DebugScenarioClock
    private lateinit var stays: SqlDelightCountryStayRepository
    private lateinit var visas: SqlDelightVisaRepository
    private lateinit var documents: SqlDelightPersonalDocumentRepository
    private lateinit var trips: SqlDelightPlannedTripRepository
    private lateinit var pings: SqlDelightLocationPingRepository
    private lateinit var clearAll: ClearAllData
    private lateinit var sampleSeeder: SampleDataSeeder
    private lateinit var seeder: DebugScenarioSeeder

    private val now = OverviewSampleData.now
    private val today: LocalDate = now.toLocalDateTime(TimeZone.UTC).date

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("nomadtrack_debug_scenarios", Context.MODE_PRIVATE)
            .edit().clear().commit()
        database = InMemoryDatabase(context)
        state = DebugScenarioState(context)
        clock = DebugScenarioClock(state)
        val crossings = SqlDelightBorderCrossingRepository(database.database, Dispatchers.Unconfined)
        val evidence = SqlDelightEvidenceRepository(database.database, Dispatchers.Unconfined)
        pings = SqlDelightLocationPingRepository(database.database, Dispatchers.Unconfined)
        val visaEvidence = SqlDelightVisaEvidenceRepository(database.database, Dispatchers.Unconfined)
        val documentEvidence =
            SqlDelightPersonalDocumentEvidenceRepository(database.database, Dispatchers.Unconfined)
        val chains = SqlDelightPingChainRepository(database.database, Dispatchers.Unconfined)
        stays = SqlDelightCountryStayRepository(
            database.database,
            crossings,
            ioDispatcher = Dispatchers.Unconfined,
            clock = clock,
        )
        visas = SqlDelightVisaRepository(database.database, Dispatchers.Unconfined, clock)
        documents = SqlDelightPersonalDocumentRepository(database.database, Dispatchers.Unconfined, clock)
        trips = SqlDelightPlannedTripRepository(database.database, Dispatchers.Unconfined, clock)
        clearAll = ClearAllData(
            stays,
            evidence,
            pings,
            visas,
            visaEvidence,
            documents,
            documentEvidence,
            crossings,
            chains,
            trips,
        )
        sampleSeeder = SampleDataSeeder(
            stayRepository = stays,
            enabled = true,
            clock = clock,
            seedGate = { state.active == null },
        )
        seeder = newSeeder()
    }

    private fun newSeeder(staysRepo: CountryStayRepository = stays): DebugScenarioSeeder =
        DebugScenarioSeeder(
            clearAllData = clearAll,
            stores = ScenarioStores(staysRepo, visas, documents, trips),
            state = state,
            sampleDataSeeder = sampleSeeder,
            dataGuard = DebugScenarioDataGuard(
                state = state,
                database = database.database,
                stays = staysRepo,
            ),
        )

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `every named scenario is reachable by its documented key`() {
        assertEquals(DebugScenario.entries.map { it.key }.toSet(), EXPECTED_KEYS)
    }

    @Test
    fun `inside-schengen-warning seeds a warning Schengen card`() = runBlocking {
        assertTrue(seeder.apply("inside-schengen-warning"))
        val loaded = load()
        assertEquals(statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 78)), StatusLevel.WARNING)
        assertEquals(78, schengenDays(loaded))
        assertEquals(StatusLevel.WARNING, schengenStatus(loaded))
        assertTrue(forecast(loaded) is SchengenForecast.Estimate)
        assertEquals(OverviewSampleData.now, clock.now())
    }

    @Test
    fun `inside-schengen-danger seeds a danger Schengen card`() = runBlocking {
        assertTrue(seeder.apply("inside-schengen-danger"))
        val loaded = load()
        assertEquals(86, schengenDays(loaded))
        assertEquals(
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, 90, 86)),
            StatusLevel.DANGER,
        )
        assertEquals(StatusLevel.DANGER, schengenStatus(loaded))
    }

    @Test
    fun `outside-visa-on-arrival seeds an outside stay permission warning`() = runBlocking {
        assertTrue(seeder.apply("outside-visa-on-arrival"))
        val loaded = load()
        val current = loaded.stays.single { it.exitAt == null }
        assertEquals("TH", current.countryCode)
        val used = inclusiveStayDays(current, now)
        assertEquals(25, used)
        assertEquals(
            statusLevel(StatusCheck.Limit(LimitKind.STAY_PERMISSION, 30, used)),
            StatusLevel.WARNING,
        )
        assertEquals(StatusLevel.WARNING, todayHero(loaded).level)
        assertEquals(NoSchengenForecastReason.OUTSIDE_AREA, unavailable(loaded).reason)
    }

    @Test
    fun `all-clear seeds a clear Today with no loud candidate`() = runBlocking {
        assertTrue(seeder.apply("all-clear"))
        val loaded = load()
        val selection = todaySelection(loaded)
        assertNotNull(selection)
        assertTrue(selection!!.allClear)
        assertTrue(todayCandidates(loaded).none(::isLoud))
        assertEquals(NoSchengenForecastReason.NOT_WITHIN_HORIZON, unavailable(loaded).reason)
    }

    @Test
    fun `little-data seeds day 9 and the too-few-recorded-days reason`() = runBlocking {
        assertTrue(seeder.apply("little-data"))
        val loaded = load()
        assertEquals(9, countRecordedDays(loaded.stays, today, now))
        assertEquals(NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS, unavailable(loaded).reason)
        assertEquals(9, unavailable(loaded).recordedDays)
    }

    @Test
    fun `forecast-too-few-recorded-days reaches the same reason as little-data`() = runBlocking {
        assertTrue(seeder.apply("forecast-too-few-recorded-days"))
        val loaded = load()
        assertEquals(9, countRecordedDays(loaded.stays, today, now))
        assertEquals(NoSchengenForecastReason.TOO_FEW_RECORDED_DAYS, unavailable(loaded).reason)
    }

    @Test
    fun `empty seeds no data at all`() = runBlocking {
        assertTrue(seeder.apply("empty"))
        val loaded = load()
        assertTrue(loaded.stays.isEmpty())
        assertTrue(loaded.visas.isEmpty())
        assertTrue(loaded.documents.isEmpty())
        assertTrue(loaded.trips.isEmpty())
        assertTrue(todayCandidates(loaded).isEmpty())
        assertEquals(0, countRecordedDays(loaded.stays, today, now))
    }

    @Test
    fun `switching scenario replaces the previous data`() = runBlocking {
        assertTrue(seeder.apply("documents-all-levels"))
        assertTrue(seeder.apply("empty"))
        val loaded = load()
        assertTrue(loaded.stays.isEmpty())
        assertTrue(loaded.documents.isEmpty())
        assertTrue(loaded.visas.isEmpty())
    }

    @Test
    fun `forecast-shown seeds an estimate where old days leave the window`() = runBlocking {
        assertTrue(seeder.apply("forecast-shown"))
        val loaded = load()
        val estimate = forecast(loaded) as SchengenForecast.Estimate
        assertEquals(78, estimate.usedToday)
        assertEquals(StatusLevel.WARNING, schengenStatus(loaded))
        assertTrue(estimate.straightLineDate < estimate.limitDate)
        assertEquals(today.plus(12, DateTimeUnit.DAY), estimate.straightLineDate)
        assertEquals(today.plus(28, DateTimeUnit.DAY), estimate.limitDate)
        assertTrue(estimate.limitDate <= today.plus(SCHENGEN_FORECAST_HORIZON_DAYS, DateTimeUnit.DAY))
    }

    @Test
    fun `forecast-not-applicable seeds an exempt citizen with no Schengen card`() = runBlocking {
        assertTrue(seeder.apply("forecast-not-applicable"))
        val loaded = load()
        val citizenships = deriveCitizenships(loaded.documents, now)
        assertTrue(isSchengenExempt(citizenships))
        assertEquals(NoSchengenForecastReason.NOT_APPLICABLE, unavailable(loaded).reason)
        assertTrue(todayCandidates(loaded).none { it is TodayCandidate.Limit && it.limitKind == TodayLimitKind.SCHENGEN })
    }

    @Test
    fun `forecast-no-current-stay seeds recorded days without an open stay`() = runBlocking {
        assertTrue(seeder.apply("forecast-no-current-stay"))
        val loaded = load()
        assertTrue(loaded.stays.none { it.exitAt == null })
        assertTrue(countRecordedDays(loaded.stays, today, now) >= 14)
        assertEquals(NoSchengenForecastReason.NO_CURRENT_STAY, unavailable(loaded).reason)
    }

    @Test
    fun `forecast-outside-area seeds a current stay outside Schengen`() = runBlocking {
        assertTrue(seeder.apply("forecast-outside-area"))
        val loaded = load()
        val current = loaded.stays.single { it.exitAt == null }
        assertFalse(current.countryCode in SCHENGEN_COUNTRIES)
        assertTrue(countRecordedDays(loaded.stays, today, now) >= 14)
        assertEquals(NoSchengenForecastReason.OUTSIDE_AREA, unavailable(loaded).reason)
    }

    @Test
    fun `forecast-limit-already-reached seeds 90 used days and a danger level`() = runBlocking {
        assertTrue(seeder.apply("forecast-limit-already-reached"))
        val loaded = load()
        assertEquals(90, schengenDays(loaded))
        assertEquals(
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, 90)),
            StatusLevel.DANGER,
        )
        assertEquals(NoSchengenForecastReason.LIMIT_ALREADY_REACHED, unavailable(loaded).reason)
    }

    @Test
    fun `forecast-not-within-horizon seeds a normal near-limit-free forecast`() = runBlocking {
        assertTrue(seeder.apply("forecast-not-within-horizon"))
        val loaded = load()
        assertTrue(countRecordedDays(loaded.stays, today, now) >= 14)
        assertEquals(13, schengenDays(loaded))
        assertEquals(NoSchengenForecastReason.NOT_WITHIN_HORIZON, unavailable(loaded).reason)
        assertTrue(todayCandidates(loaded).none(::isLoud))
    }

    @Test
    fun `documents-all-levels seeds every document kind at normal warning danger and expired`() = runBlocking {
        assertTrue(seeder.apply("documents-all-levels"))
        val loaded = load()
        val candidates = buildVisasDocuments(
            VisasDocumentsInput(
                today = today,
                now = now,
                currentStay = loaded.stays.firstOrNull { it.exitAt == null },
                visas = loaded.visas,
                personalDocuments = loaded.documents,
                plannedTrips = loaded.trips,
                tz = TimeZone.UTC,
            ),
        )
        val personalTypes = loaded.documents.map { it.type }.toSet()
        assertEquals(PersonalDocumentType.entries.toSet(), personalTypes)

        DocumentKind.entries.forEach { kind ->
            val ofKind = candidates.filter { it.kind == kind }
            val normal = ofKind.single { c ->
                c.daysUntilExpiry!! > 0 && level(kind, c.daysUntilExpiry!!) == StatusLevel.NORMAL
            }
            val warning = ofKind.single { c ->
                c.daysUntilExpiry!! > 0 && level(kind, c.daysUntilExpiry!!) == StatusLevel.WARNING
            }
            val danger = ofKind.single { c ->
                c.daysUntilExpiry!! >= 0 && level(kind, c.daysUntilExpiry!!) == StatusLevel.DANGER
            }
            val expired = ofKind.single { it.daysUntilExpiry!! < 0 }
            assertEquals(StatusLevel.NORMAL, normal.level)
            assertEquals(StatusLevel.WARNING, warning.level)
            assertEquals(StatusLevel.DANGER, danger.level)
            assertEquals(StatusLevel.NORMAL, expired.level)
            assertEquals(ExpiredDocumentState.QUIET_SUPERSEDED, expired.expiredState)
        }
    }

    @Test
    fun `planned-trip-visa-conflict seeds a danger visa trip and a warning Schengen trip`() = runBlocking {
        assertTrue(seeder.apply("planned-trip-visa-conflict"))
        val loaded = load()
        val citizenships = deriveCitizenships(loaded.documents, now)
        val simulation = simulateTrips(
            realStays = loaded.stays,
            plannedTrips = loaded.trips,
            visas = loaded.visas,
            citizenships = citizenships,
            today = today,
            taxYearStartMonth = 1,
            now = now,
        )
        val spain = simulation.projections.filterIsInstance<TripProjection.Schengen>()
            .single { it.countryCode == "ES" }
        assertEquals(85, spain.projectedDays)
        assertEquals(5, spain.daysLeft)
        assertEquals(0, spain.daysOver)
        assertEquals(
            statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, 85)),
            StatusLevel.WARNING,
        )
        assertEquals(StatusLevel.WARNING, spain.level)

        val japan = simulation.projections.filterIsInstance<TripProjection.Visa>()
            .single { it.countryCode == "JP" }
        assertEquals(TripVisaStatus.EXPIRES_BEFORE_TRIP, japan.status)
        assertEquals(StatusLevel.DANGER, japan.level)

        val loud = selectTripLoudElement(simulation.projections)
        assertNotNull(loud)
        assertEquals(StatusLevel.DANGER, loud!!.level)
        assertEquals("JP", loud.countryCode)
    }

    @Test
    fun `reset restores the normal sample data and clears the fixed today`() = runBlocking {
        assertTrue(seeder.apply("documents-all-levels"))
        assertTrue(seeder.apply("normal"))
        val loaded = load()
        assertNull(state.active)
        assertTrue(loaded.documents.isEmpty())
        assertTrue(loaded.visas.isEmpty())
        assertTrue(loaded.trips.isEmpty())
        assertEquals(6, loaded.stays.size)
        assertEquals("DE", loaded.stays.single { it.exitAt == null }.countryCode)
    }

    @Test
    fun `unknown scenario name leaves the data untouched`() = runBlocking {
        assertFalse(seeder.apply("not-a-scenario"))
        val loaded = load()
        assertTrue(loaded.stays.isEmpty())
    }

    @Test
    fun `a scenario can replace the normal sample data`() = runBlocking {
        sampleSeeder.seedIfEmpty()
        assertEquals(6, stays.count())

        assertTrue(seeder.apply("inside-schengen-warning"))

        assertEquals(DebugScenario.INSIDE_SCHENGEN_WARNING, state.active)
        assertEquals(1, stays.getAll().size)
    }

    @Test
    fun `refuses to replace real tracking data`() = runBlocking {
        stays.insertOpenStay(
            countryCode = "FR",
            entryAt = now - 10.days,
            entryLat = null,
            entryLng = null,
            confidence = StayConfidence.HIGH,
        )

        assertFalse(seeder.apply("empty"))
        assertNull(state.active)
        assertEquals("FR", stays.getAll().single().countryCode)
    }

    @Test
    fun `refuses to replace sample data after the user adds a ping`() = runBlocking {
        sampleSeeder.seedIfEmpty()
        pings.insert(
            timestamp = now,
            latitude = 52.52,
            longitude = 13.40,
            accuracyMeters = null,
            countryCode = "DE",
            source = PingSource.GPS,
        )

        assertFalse(seeder.apply("empty"))
        assertNull(state.active)
        assertEquals(6, stays.getAll().size)
        assertEquals(1, pings.count())
    }

    @Test
    fun `refuses to replace data when only a sealed chain row is present`() = runBlocking {
        sampleSeeder.seedIfEmpty()
        database.database.pingChainQueries.insertDay(
            day_epoch = 20_600,
            digest = "d",
            prev_hash = "GENESIS",
            chain_hash = "c",
            ping_count = 1,
            sealed_at = now.toEpochMilliseconds(),
        )

        assertFalse(seeder.apply("empty"))
        assertNull(state.active)
        assertEquals(6, stays.getAll().size)
        assertEquals(1L, database.database.pingChainQueries.countAll().executeAsOne())
    }

    @Test
    fun `a failed seed does not activate the scenario`() = runBlocking {
        val failingStays = object : CountryStayRepository by stays {
            override suspend fun insertOpenStay(
                countryCode: String,
                entryAt: Instant,
                entryLat: Double?,
                entryLng: Double?,
                confidence: StayConfidence,
                source: StaySource,
                notes: String?,
            ): Long = error("seed failed")
        }
        val failingSeeder = newSeeder(failingStays)

        val result = runCatching { failingSeeder.apply("inside-schengen-warning") }

        assertTrue(result.isFailure)
        assertNull(state.active)
        assertTrue(load().stays.isEmpty())
        assertEquals(0L, database.database.visasQueries.countAll().executeAsOne())
        assertTrue(seeder.apply("inside-schengen-warning"))
        assertEquals(DebugScenario.INSIDE_SCHENGEN_WARNING, state.active)
    }

    private suspend fun load(): Loaded = Loaded(
        stays = stays.getAll(),
        visas = visas.getAll(),
        documents = documents.getAll(),
        trips = trips.getAll(),
    )

    private fun schengenDays(loaded: Loaded): Int =
        calculateSchengenDays(loaded.stays, today, now)

    private fun schengenStatus(loaded: Loaded): StatusLevel =
        statusLevel(StatusCheck.Limit(LimitKind.SCHENGEN, SCHENGEN_THRESHOLD_DAYS, schengenDays(loaded)))

    private fun forecast(loaded: Loaded): SchengenForecast =
        forecastSchengenLimit(
            stays = loaded.stays,
            today = today,
            schengenApplies = !isSchengenExempt(deriveCitizenships(loaded.documents, now)),
            now = now,
        )

    private fun unavailable(loaded: Loaded): SchengenForecast.Unavailable =
        forecast(loaded) as SchengenForecast.Unavailable

    private fun todayCandidates(loaded: Loaded) = buildTodayCandidates(
        TodayLimitInputs(
            today = today,
            now = now,
            currentStay = loaded.stays.firstOrNull { it.exitAt == null },
            daysInCurrentCountry = loaded.stays.firstOrNull { it.exitAt == null }?.let { current ->
                computePeriodStats(loaded.stays, 1, now, TimeZone.UTC).daysByCountry[current.countryCode]
            } ?: 0,
            schengenDays = schengenDays(loaded),
            recordedDays = countRecordedDays(loaded.stays, today, now),
            schengenApplies = !isSchengenExempt(deriveCitizenships(loaded.documents, now)),
            visas = loaded.visas,
            personalDocuments = loaded.documents,
            plannedTrips = loaded.trips,
            tz = TimeZone.UTC,
        ),
    )

    private fun todaySelection(loaded: Loaded) = selectTodayHero(todayCandidates(loaded))

    private fun todayHero(loaded: Loaded) = todaySelection(loaded)!!.hero

    private fun isLoud(candidate: com.fahrnerlabs.nomadtrack.domain.usecase.TodayCandidate): Boolean =
        candidate.level == StatusLevel.WARNING || candidate.level == StatusLevel.DANGER

    private fun level(kind: DocumentKind, daysLeft: Int): StatusLevel =
        statusLevel(StatusCheck.Expiry(kind, daysLeft))

    private data class Loaded(
        val stays: List<CountryStay>,
        val visas: List<Visa>,
        val documents: List<PersonalDocument>,
        val trips: List<PlannedTrip>,
    )

    private companion object {
        val EXPECTED_KEYS = setOf(
            "inside-schengen-warning",
            "inside-schengen-danger",
            "outside-visa-on-arrival",
            "all-clear",
            "little-data",
            "empty",
            "forecast-shown",
            "forecast-not-applicable",
            "forecast-too-few-recorded-days",
            "forecast-no-current-stay",
            "forecast-outside-area",
            "forecast-limit-already-reached",
            "forecast-not-within-horizon",
            "documents-all-levels",
            "planned-trip-visa-conflict",
        )
    }
}
