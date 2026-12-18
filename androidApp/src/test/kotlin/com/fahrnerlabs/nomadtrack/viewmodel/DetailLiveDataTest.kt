package com.fahrnerlabs.nomadtrack.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBorderCrossingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightPlannedTripRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaEvidenceRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightVisaRepository
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.usecase.VisasDocumentSource
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.ExifReader
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsDocumentReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsLimitReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsTripVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import com.fahrnerlabs.nomadtrack.ui.viewmodel.VisasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class DetailLiveDataTest {

    private val context = RuntimeEnvironment.getApplication()
    private val clock: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-16T12:00:00Z")
    }
    private lateinit var database: InMemoryDatabase
    private lateinit var crossings: SqlDelightBorderCrossingRepository
    private lateinit var stays: SqlDelightCountryStayRepository
    private lateinit var visas: SqlDelightVisaRepository
    private lateinit var visaEvidence: SqlDelightVisaEvidenceRepository
    private lateinit var documents: SqlDelightPersonalDocumentRepository
    private lateinit var documentEvidence: SqlDelightPersonalDocumentEvidenceRepository
    private lateinit var evidence: SqlDelightEvidenceRepository
    private lateinit var pings: SqlDelightLocationPingRepository
    private lateinit var trips: SqlDelightPlannedTripRepository
    private val viewModels = mutableListOf<ViewModel>()

    private fun <T : ViewModel> track(viewModel: T): T = viewModel.also { viewModels += it }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = InMemoryDatabase(context)
        val db = database.database
        crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, clock)
        visas = SqlDelightVisaRepository(db, Dispatchers.Unconfined, clock)
        visaEvidence = SqlDelightVisaEvidenceRepository(db, Dispatchers.Unconfined)
        documents = SqlDelightPersonalDocumentRepository(db, Dispatchers.Unconfined, clock)
        documentEvidence = SqlDelightPersonalDocumentEvidenceRepository(db, Dispatchers.Unconfined)
        evidence = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined)
        pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        trips = SqlDelightPlannedTripRepository(db, Dispatchers.Unconfined, clock)
    }

    @After
    fun tearDown() {
        runBlocking {
            viewModels.forEach { viewModel ->
                viewModel.viewModelScope.coroutineContext[Job]?.cancelAndJoin()
            }
        }
        viewModels.clear()
        Dispatchers.resetMain()
        database.close()
    }

    private suspend fun insertVisa(country: String = "JP", notes: String? = null): Long =
        visas.insert(
            countryCode = country,
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = "V1",
            issuedAt = null,
            validFrom = Instant.parse("2026-01-01T00:00:00Z"),
            validUntil = Instant.parse("2027-01-01T00:00:00Z"),
            maxStayDays = 90,
            multiEntry = false,
            notes = notes,
            createdAt = clock.now(),
        )

    private fun visaDetail(visaId: Long) = track(VisaDetailViewModel(
        visaId = visaId,
        visaRepository = visas,
        visaEvidenceRepository = visaEvidence,
        evidenceFileStore = EvidenceFileStore(context),
        reminderTriggers = VisaReminderTriggers(context, SharedPrefsVisaReminderStore(context)),
        limitReminderTriggers = LimitReminderTriggers(context, SharedPrefsLimitReminderStore(context)),
        clock = clock,
    ))

    private suspend fun insertDocument(notes: String? = null): Long =
        documents.insert(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = "P1",
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = Instant.parse("2030-01-01T00:00:00Z"),
            notes = notes,
            createdAt = clock.now(),
        )

    private fun documentDetail(documentId: Long) = track(PersonalDocumentDetailViewModel(
        documentId = documentId,
        repository = documents,
        evidenceRepository = documentEvidence,
        evidenceFileStore = EvidenceFileStore(context),
        reminderTriggers = DocumentReminderTriggers(context, SharedPrefsDocumentReminderStore(context)),
        clock = clock,
    ))

    private fun stayDetail(stayId: Long) = track(StayDetailViewModel(
        stayId = stayId,
        stayRepository = stays,
        evidenceRepository = evidence,
        visaRepository = visas,
        pingRepository = pings,
        crossingsRepository = crossings,
        evidenceFileStore = EvidenceFileStore(context),
        exifReader = ExifReader(context),
        reverseGeocoder = object : ReverseGeocoder {
            override suspend fun resolveCountryCode(latitude: Double, longitude: Double): String? = null
        },
        observeCitizenships = ObserveCitizenships(documents, clock),
        clock = clock,
    ))

    private suspend fun insertCrossings() = run {
        val start = Instant.parse("2026-12-01T00:00:00Z")
        val entry = Instant.parse("2026-12-05T00:00:00Z")
        crossings.insert(
            departureAt = start,
            arrivalAt = start,
            fromCountryCode = null,
            toCountryCode = "DE",
            source = CrossingSource.BASELINE,
            createdAt = start,
        )
        crossings.insert(
            departureAt = entry,
            arrivalAt = entry,
            fromCountryCode = "DE",
            toCountryCode = "TH",
            source = CrossingSource.MANUAL,
            createdAt = entry,
        )
    }

    private fun tripEditor(tripId: Long?) = track(PlannedTripEditorViewModel(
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
    ))

    @Test
    fun `refreshed visas list opens the detail by the new id after records are replaced`() = runBlocking {
        insertVisa(notes = "first")
        visas.deleteAll()
        val newId = insertVisa(notes = "restored")
        val list = track(VisasViewModel(
            visas,
            documents,
            stays,
            trips,
            AndroidUserPreferences(context),
            clock,
        ))
        val state = withTimeout(5_000) {
            list.state.first { !it.isLoading && it.documentCount == 1 }
        }
        val listedId = state.loud?.id
            ?: state.sections.flatMap { it.documents }.single { it.source == VisasDocumentSource.VISA }.id
        assertEquals(newId, listedId)

        val detail = visaDetail(listedId)
        val loaded = withTimeout(5_000) { detail.visa.first { it != null } }
        assertEquals(newId, loaded!!.id)
        assertEquals("restored", loaded.notes)
    }

    @Test
    fun `visa detail shows a replaced record by the new id`() = runBlocking {
        insertVisa(notes = "first")
        visas.deleteAll()
        val newId = insertVisa(country = "FR", notes = "restored")

        val detail = visaDetail(newId)
        val loaded = withTimeout(5_000) { detail.visa.first { it != null } }
        assertEquals(newId, loaded!!.id)
        assertEquals("FR", loaded.countryCode)
        assertEquals("restored", loaded.notes)
    }

    @Test
    fun `visa detail follows the current record and clears when it is replaced`() = runBlocking {
        val oldId = insertVisa(notes = "first")
        val detail = visaDetail(oldId)
        withTimeout(5_000) { detail.visa.first { it?.id == oldId } }

        visas.update(
            id = oldId,
            countryCode = "JP",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = "V1",
            issuedAt = null,
            validFrom = Instant.parse("2026-01-01T00:00:00Z"),
            validUntil = Instant.parse("2027-01-01T00:00:00Z"),
            maxStayDays = 90,
            multiEntry = false,
            notes = "edited",
        )
        val updated = withTimeout(5_000) { detail.visa.first { it?.notes == "edited" } }
        assertEquals("edited", updated!!.notes)

        visas.deleteAll()
        insertVisa(notes = "replaced")
        val cleared = withTimeout(5_000) { detail.visa.first { it == null } }
        assertNull(cleared)
    }

    @Test
    fun `personal document detail shows a replaced record by the new id`() = runBlocking {
        insertDocument(notes = "first")
        documents.deleteAll()
        val newId = insertDocument(notes = "restored")

        val detail = documentDetail(newId)
        val loaded = withTimeout(5_000) { detail.document.first { it != null } }
        assertEquals(newId, loaded!!.id)
        assertEquals("restored", loaded.notes)
    }

    @Test
    fun `personal document detail follows the current record and clears when it is replaced`() = runBlocking {
        val oldId = insertDocument(notes = "first")
        val detail = documentDetail(oldId)
        withTimeout(5_000) { detail.document.first { it?.id == oldId } }

        documents.update(
            id = oldId,
            type = PersonalDocumentType.PASSPORT,
            countryCode = "DE",
            documentNumber = "P1",
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = Instant.parse("2030-01-01T00:00:00Z"),
            notes = "edited",
        )
        val updated = withTimeout(5_000) { detail.document.first { it?.notes == "edited" } }
        assertEquals("edited", updated!!.notes)

        documents.deleteAll()
        insertDocument(notes = "replaced")
        assertNull(withTimeout(5_000) { detail.document.first { it == null } })
    }

    @Test
    fun `stay detail shows a replaced stay by the new id`() = runBlocking {
        insertCrossings()
        val oldStayId = stays.getAll().first { it.countryCode == "TH" }.id
        crossings.deleteAll()
        insertCrossings()
        val newStayId = stays.getAll().first { it.countryCode == "TH" }.id

        val detail = stayDetail(newStayId)
        val loaded = withTimeout(5_000) { detail.state.first { it != null } }
        assertEquals(newStayId, loaded!!.stay.id)
        assertEquals("TH", loaded.stay.countryCode)
        assertNotNull(oldStayId)
    }

    @Test
    fun `stay detail follows crossing edits and clears when the stay is replaced`() = runBlocking {
        insertCrossings()
        val stay = stays.getAll().first { it.countryCode == "TH" }
        val detail = stayDetail(stay.id)
        withTimeout(5_000) { detail.state.first { it?.stay?.id == stay.id } }

        val entry = crossings.getAll().first { it.toCountryCode == "TH" }
        crossings.update(
            id = entry.id,
            departureAt = entry.departureAt,
            arrivalAt = entry.arrivalAt,
            fromCountryCode = entry.fromCountryCode,
            toCountryCode = entry.toCountryCode,
            notes = "edited crossing",
            source = entry.source,
        )
        val updated = withTimeout(5_000) { detail.state.first { it?.stay?.notes == "edited crossing" } }
        assertEquals("edited crossing", updated!!.stay.notes)

        crossings.deleteAll()
        insertCrossings()
        assertNull(withTimeout(5_000) { detail.state.first { it == null } })
    }

    @Test
    fun `planned trip editor shows a replaced trip by the new id`() = runBlocking {
        trips.insert(
            countryCode = "DE",
            startDate = LocalDate(2026, 12, 1),
            endDate = LocalDate(2026, 12, 5),
            status = PlannedTripStatus.TENTATIVE,
            notes = "first",
            createdAt = clock.now(),
        )
        trips.deleteAll()
        val newId = trips.insert(
            countryCode = "FR",
            startDate = LocalDate(2026, 12, 2),
            endDate = LocalDate(2026, 12, 6),
            status = PlannedTripStatus.BOOKED,
            notes = "restored",
            createdAt = clock.now(),
        )

        val editor = tripEditor(newId)
        val initial = withTimeout(5_000) { editor.initial.first { it != null } }
        assertEquals("FR", initial!!.countryCode)
        assertEquals("restored", initial.notes)
        assertEquals(PlannedTripStatus.BOOKED, initial.status)
    }
}
