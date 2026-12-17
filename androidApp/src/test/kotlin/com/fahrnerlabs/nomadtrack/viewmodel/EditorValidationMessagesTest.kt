package com.fahrnerlabs.nomadtrack.viewmodel

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.Evidence
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocument
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTrip
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripEvidence
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.model.StaySource
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.EvidenceRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderMarker
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.R
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class EditorValidationMessagesTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `personal document missing country reports the localized resource`() = runTest(dispatcher) {
        val viewModel = PersonalDocumentEditorViewModel(
            documentId = null,
            repository = FailingPersonalDocumentRepository(),
            reminderTriggers = DocumentReminderTriggers(context, NoopDocumentReminderStore),
        )

        viewModel.save(PersonalDocumentFormFields.empty())

        assertEquals(
            R.string.documents_issuing_country_required,
            (viewModel.result.value as SaveResult.Failed).message,
        )
    }

    @Test
    fun `personal document save failure reports the localized generic resource`() = runTest(dispatcher) {
        val viewModel = PersonalDocumentEditorViewModel(
            documentId = null,
            repository = FailingPersonalDocumentRepository(),
            reminderTriggers = DocumentReminderTriggers(context, NoopDocumentReminderStore),
        )

        viewModel.save(PersonalDocumentFormFields.empty().copy(countryCode = "DE"))

        assertEquals(
            R.string.comp_save_failed,
            (viewModel.result.value as SaveResult.Failed).message,
        )
    }

    @Test
    fun `visa missing country and dates reports the localized resource`() = runTest(dispatcher) {
        val viewModel = VisaEditorViewModel(
            visaId = null,
            initialCountryCode = null,
            visaRepository = FailingVisaRepository(),
            reminderTriggers = VisaReminderTriggers(context, NoopVisaReminderStore),
            limitReminderTriggers = LimitReminderTriggers(context, NoopLimitReminderStore),
        )

        viewModel.save(VisaFormFields.empty())

        assertEquals(
            R.string.visadetail_country_dates_required,
            (viewModel.result.value as SaveResult.Failed).message,
        )
    }

    @Test
    fun `visa valid until before valid from reports the localized resource`() = runTest(dispatcher) {
        val viewModel = VisaEditorViewModel(
            visaId = null,
            initialCountryCode = null,
            visaRepository = FailingVisaRepository(),
            reminderTriggers = VisaReminderTriggers(context, NoopVisaReminderStore),
            limitReminderTriggers = LimitReminderTriggers(context, NoopLimitReminderStore),
        )

        viewModel.save(
            VisaFormFields.empty().copy(
                countryCode = "DE",
                validFromEpochMs = 2_000L,
                validUntilEpochMs = 1_000L,
            ),
        )

        assertEquals(
            R.string.visadetail_valid_until_before_valid_from,
            (viewModel.result.value as SaveResult.Failed).message,
        )
    }

    @Test
    fun `planned trip save failure reports the localized generic resource`() = runTest(dispatcher) {
        val viewModel = PlannedTripEditorViewModel(
            tripId = null,
            repository = FailingPlannedTripRepository(),
            evidenceFileStore = EvidenceFileStore(context),
            reminderTriggers = TripVisaReminderTriggers(context, NoopTripVisaReminderStore),
            stayRepository = UnusedCountryStayRepository(),
            evidenceRepository = UnusedEvidenceRepository(),
            visaRepository = FailingVisaRepository(),
            observeCitizenships = ObserveCitizenships(FailingPersonalDocumentRepository(), kotlin.time.Clock.System),
            userPreferences = AndroidUserPreferences(context),
        )

        viewModel.save(
            countryCode = "DE",
            startDate = LocalDate(2026, 1, 1),
            endDate = LocalDate(2026, 1, 2),
            status = PlannedTripStatus.TENTATIVE,
            notes = "",
        )

        assertEquals(
            R.string.comp_save_failed,
            (viewModel.result.value as SaveResult.Failed).message,
        )
    }
}

private class FailingPersonalDocumentRepository : PersonalDocumentRepository {
    override fun observeAll(): Flow<List<PersonalDocument>> = flowOf(emptyList())

    override suspend fun getAll(): List<PersonalDocument> = notUsed()

    override suspend fun getById(id: Long): PersonalDocument? = notUsed()

    override suspend fun getByType(type: PersonalDocumentType): List<PersonalDocument> = notUsed()

    override suspend fun insert(
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
        createdAt: Instant?,
    ): Long = error("boom")

    override suspend fun update(
        id: Long,
        type: PersonalDocumentType,
        countryCode: String,
        documentNumber: String?,
        fullName: String?,
        nationality: String?,
        issuedAt: Instant?,
        validUntil: Instant?,
        notes: String?,
    ): Unit = notUsed()

    override suspend fun deleteById(id: Long): Unit = notUsed()

    override suspend fun deleteAll(): Unit = notUsed()

    override suspend fun count(): Long = notUsed()
}

private class FailingVisaRepository : VisaRepository {
    override fun observeAll(): Flow<List<Visa>> = flowOf(emptyList())

    override suspend fun getAll(): List<Visa> = notUsed()

    override suspend fun getById(id: Long): Visa? = notUsed()

    override suspend fun getByCountry(countryCode: String): List<Visa> = notUsed()

    override suspend fun getActiveAt(instant: Instant): List<Visa> = notUsed()

    override suspend fun insert(
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
        createdAt: Instant?,
    ): Long = notUsed()

    override suspend fun update(
        id: Long,
        countryCode: String,
        type: VisaType,
        scope: VisaScope,
        documentNumber: String?,
        issuedAt: Instant?,
        validFrom: Instant,
        validUntil: Instant,
        maxStayDays: Int?,
        multiEntry: Boolean,
        notes: String?,
    ): Unit = notUsed()

    override suspend fun deleteById(id: Long): Unit = notUsed()

    override suspend fun deleteAll(): Unit = notUsed()

    override suspend fun count(): Long = notUsed()
}

private object NoopLimitReminderStore : LimitReminderStore {
    override suspend fun marker(limitKey: String): LimitReminderMarker? = null
    override suspend fun setMarker(limitKey: String, marker: LimitReminderMarker): Unit = Unit
    override suspend fun clearForLimit(limitKey: String): Unit = Unit
    override suspend fun clearAll(): Unit = Unit
}

private object NoopDocumentReminderStore : DocumentReminderStore {
    override suspend fun lastFiredBucket(documentId: Long): Int? = null
    override suspend fun setLastFiredBucket(documentId: Long, bucket: Int): Unit = Unit
    override suspend fun clearForDocument(documentId: Long): Unit = Unit
    override suspend fun clearAll(): Unit = Unit
}

private object NoopVisaReminderStore : VisaReminderStore {
    override suspend fun lastFiredBucket(visaId: Long): Int? = null
    override suspend fun setLastFiredBucket(visaId: Long, bucket: Int): Unit = Unit
    override suspend fun lastFiredWarningLead(visaId: Long): Int? = null
    override suspend fun setLastFiredWarningLead(visaId: Long, warningLead: Int): Unit = Unit
    override suspend fun clearForVisa(visaId: Long): Unit = Unit
    override suspend fun clearAll(): Unit = Unit
}

private class FailingPlannedTripRepository : PlannedTripRepository {
    override fun observeAll(): Flow<List<PlannedTrip>> = flowOf(emptyList())

    override suspend fun getAll(): List<PlannedTrip> = notUsed()

    override suspend fun getById(id: Long): PlannedTrip? = notUsed()

    override suspend fun insert(
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
        createdAt: Instant?,
    ): Long = error("boom")

    override suspend fun update(
        id: Long,
        countryCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
        status: PlannedTripStatus,
        notes: String?,
    ): Unit = notUsed()

    override suspend fun deleteById(id: Long): Unit = notUsed()

    override suspend fun deleteAll(): Unit = notUsed()

    override suspend fun count(): Long = notUsed()

    override fun observeEvidence(tripId: Long): Flow<List<PlannedTripEvidence>> = notUsed()

    override suspend fun getAllEvidence(): List<PlannedTripEvidence> = notUsed()

    override suspend fun getEvidenceById(id: Long): PlannedTripEvidence? = notUsed()

    override suspend fun insertEvidence(
        tripId: Long,
        type: EvidenceType,
        filePath: String,
        createdAt: Instant?,
    ): Long = notUsed()

    override suspend fun deleteEvidenceById(id: Long): Unit = notUsed()

    override suspend fun deleteAllEvidence(): Unit = notUsed()
}

private class UnusedCountryStayRepository : CountryStayRepository {
    override fun observeAll(): Flow<List<CountryStay>> = flowOf(emptyList())

    override fun observeCurrent(): Flow<CountryStay?> = notUsed()

    override suspend fun getAll(): List<CountryStay> = notUsed()

    override suspend fun getCurrent(): CountryStay? = notUsed()

    override suspend fun getById(id: Long): CountryStay? = notUsed()

    override suspend fun count(): Long = notUsed()

    override suspend fun deleteAll(): Unit = notUsed()

    override suspend fun deleteById(id: Long): Unit = notUsed()

    override suspend fun insertOpenStay(
        countryCode: String,
        entryAt: Instant,
        entryLat: Double?,
        entryLng: Double?,
        confidence: StayConfidence,
        source: StaySource,
        notes: String?,
    ): Long = notUsed()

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
    ): Long = notUsed()

    override suspend fun closeStay(id: Long, exitAt: Instant, exitLat: Double?, exitLng: Double?): Unit = notUsed()

    override suspend fun updateStay(
        id: Long,
        countryCode: String,
        entryAt: Instant,
        exitAt: Instant?,
        confidence: StayConfidence,
        notes: String?,
    ): Unit = notUsed()

    override suspend fun splitStay(id: Long, atInstant: Instant): Long = notUsed()

    override suspend fun mergeStays(firstId: Long, secondId: Long): Long = notUsed()
}

private class UnusedEvidenceRepository : EvidenceRepository {
    override fun observeForCountryWindow(country: String, fromAt: Instant, toAt: Instant): Flow<List<Evidence>> =
        notUsed()

    override fun observeForCrossing(crossingId: Long): Flow<List<Evidence>> = notUsed()

    override fun observeAll(): Flow<List<Evidence>> = notUsed()

    override suspend fun getAll(): List<Evidence> = notUsed()

    override suspend fun insert(
        type: EvidenceType,
        filePath: String,
        createdAt: Instant,
        latitude: Double?,
        longitude: Double?,
        geotagCountryCode: String?,
        startDate: LocalDate?,
        endDate: LocalDate?,
        countryCode: String?,
        crossingId: Long?,
    ): Long = notUsed()

    override suspend fun deleteById(id: Long): Unit = notUsed()

    override suspend fun deleteAll(): Unit = notUsed()
}

private object NoopTripVisaReminderStore : TripVisaReminderStore {
    override suspend fun lastFiredBucket(tripId: Long): Int? = null
    override suspend fun setLastFiredBucket(tripId: Long, bucket: Int): Unit = Unit
    override suspend fun clearForTrip(tripId: Long): Unit = Unit
    override suspend fun clearAll(): Unit = Unit
}

private fun <T> notUsed(): T = throw UnsupportedOperationException("not used in this test")
