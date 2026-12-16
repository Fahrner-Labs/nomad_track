package com.fahrnerlabs.nomadtrack.viewmodel

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsTripVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class PlannedTripEditorPreviewViewModelTest {

    private val context = RuntimeEnvironment.getApplication()
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2027-01-01T12:00:00Z")
    }
    private lateinit var previousTimeZone: TimeZone
    private lateinit var database: InMemoryDatabase
    private lateinit var trips: SqlDelightPlannedTripRepository
    private lateinit var stays: SqlDelightCountryStayRepository
    private lateinit var visas: SqlDelightVisaRepository
    private lateinit var documents: SqlDelightPersonalDocumentRepository
    private lateinit var evidence: SqlDelightEvidenceRepository

    @Before
    fun setUp() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = InMemoryDatabase(context)
        val db = database.database
        val crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, clock)
        visas = SqlDelightVisaRepository(db, Dispatchers.Unconfined, clock)
        documents = SqlDelightPersonalDocumentRepository(db, Dispatchers.Unconfined, clock)
        evidence = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined)
        trips = SqlDelightPlannedTripRepository(db, Dispatchers.Unconfined, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
        TimeZone.setDefault(previousTimeZone)
    }

    private fun viewModel(tripId: Long? = null) = PlannedTripEditorViewModel(
        tripId = tripId,
        repository = trips,
        evidenceFileStore = EvidenceFileStore(context),
        reminderTriggers = TripVisaReminderTriggers(context, SharedPrefsTripVisaReminderStore(context)),
        stayRepository = stays,
        evidenceRepository = evidence,
        visaRepository = visas,
        observeCitizenships = ObserveCitizenships(documents, clock),
        userPreferences = AndroidUserPreferences(context),
        clock = clock,
    )

    @Test
    fun `draft updates recompute the live projection`() = runBlocking {
        val vm = viewModel()
        vm.updateDraft("ES", LocalDate(2027, 3, 3), LocalDate(2027, 4, 14))
        val first = withTimeout(5_000) {
            vm.preview.first { !it.draft && it.lengthDays == 43 }
        }
        assertEquals(43, first.schengen?.projectedDays)
        assertTrue(first.noRecordedDays)

        vm.updateDraft("ES", LocalDate(2027, 3, 3), LocalDate(2027, 3, 10))
        val second = withTimeout(5_000) {
            vm.preview.first { !it.draft && it.lengthDays == 8 }
        }
        assertEquals(8, second.schengen?.projectedDays)
        assertEquals(8, second.residency?.projectedDays)
    }

    @Test
    fun `overlap with a saved trip is reported live for the later trip`() = runBlocking {
        trips.insert(
            countryCode = "JP",
            startDate = LocalDate(2027, 1, 20),
            endDate = LocalDate(2027, 2, 10),
            status = PlannedTripStatus.BOOKED,
            notes = null,
        )
        val vm = viewModel()
        vm.updateDraft("ES", LocalDate(2027, 2, 5), LocalDate(2027, 2, 12))

        val preview = withTimeout(5_000) {
            vm.preview.first { !it.draft && it.overlaps.isNotEmpty() }
        }
        val overlap = preview.overlaps.single()
        assertEquals("Japan", overlap.otherCountryName)
        assertEquals(6, overlap.overlapDays)
        assertTrue(overlap.thisTripCountsOverlap)
        assertTrue(overlap.thisTripStartsLater)
        assertEquals(8, overlap.thisTripDays)
    }

    @Test
    fun `editing a trip does not count it twice or overlap with itself`() = runBlocking {
        val id = trips.insert(
            countryCode = "ES",
            startDate = LocalDate(2027, 2, 5),
            endDate = LocalDate(2027, 2, 12),
            status = PlannedTripStatus.BOOKED,
            notes = null,
        )
        val vm = viewModel(tripId = id)
        withTimeout(5_000) { vm.initial.first { it != null } }
        vm.updateDraft("ES", LocalDate(2027, 2, 5), LocalDate(2027, 2, 12))

        val preview = withTimeout(5_000) {
            vm.preview.first { !it.draft && it.lengthDays == 8 }
        }
        assertFalse(preview.hasOverlap)
        assertEquals(8, preview.schengen?.projectedDays)
    }

    @Test
    fun `new draft wins a same-start tie as the later-saved trip`() = runBlocking {
        trips.insert(
            countryCode = "FR",
            startDate = LocalDate(2027, 3, 1),
            endDate = LocalDate(2027, 3, 10),
            status = PlannedTripStatus.BOOKED,
            notes = null,
        )
        val vm = viewModel()
        vm.updateDraft("DE", LocalDate(2027, 3, 1), LocalDate(2027, 3, 5))

        val preview = withTimeout(5_000) {
            vm.preview.first { !it.draft && it.lengthDays == 5 && it.overlaps.isNotEmpty() }
        }
        val overlap = preview.overlaps.single()
        assertEquals("France", overlap.otherCountryName)
        assertEquals(5, overlap.overlapDays)
        assertTrue(overlap.thisTripCountsOverlap)
        assertFalse(overlap.thisTripStartsLater)
        assertEquals(5, overlap.thisTripDays)
        assertEquals(5, preview.residency?.projectedDays)
        assertEquals(5, preview.schengen?.projectedDays)
    }

}
