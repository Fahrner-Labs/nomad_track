package com.fahrnerlabs.nomadtrack.backup

import android.app.Application
import android.content.Context
import android.net.Uri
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
import com.fahrnerlabs.nomadtrack.domain.backup.BackupBuilder
import com.fahrnerlabs.nomadtrack.domain.backup.BackupManifest
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestorer
import com.fahrnerlabs.nomadtrack.domain.backup.InspectBackup
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsDocumentReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsLimitReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsTripVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsVisaReminderStore
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile
import kotlin.time.Clock

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class BackupControllerTest {

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var context: Context
    private lateinit var database: InMemoryDatabase
    private lateinit var file: File

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences("nomadtrack_user", Context.MODE_PRIVATE).edit().clear().commit()
        database = InMemoryDatabase(context)
        file = File(context.cacheDir, "controller-test-${System.nanoTime()}.zip")
    }

    @After
    fun tearDown() {
        database.close()
        file.delete()
        context.getSharedPreferences("nomadtrack_user", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun exportThenImportAppliesSettingsAfterRestoringData() = runBlocking {
        val preferences = AndroidUserPreferences(context)
        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 25)
        preferences.setDocumentRemindersEnabled(false)
        preferences.setLimitRemindersEnabled(true)
        preferences.setAutoBackupEnabled(true)
        preferences.setAutoBackupIntervalDays(14)
        preferences.setPdfExportLanguage(PdfExportLanguage.GERMAN)
        val tracking = FakeTracking(enabled = true)
        val appLanguage = FakeAppLanguage("de")
        val settings = AndroidBackupSettingsStore(preferences, tracking, appLanguage)
        val controller = controller(preferences, settings)

        val uri = Uri.fromFile(file)
        assertTrue(controller.export(uri).isSuccess)

        ZipFile(file).use { zip ->
            val text = zip.getInputStream(zip.getEntry("manifest.json")).use {
                it.readBytes().toString(Charsets.UTF_8)
            }
            val manifest = json.decodeFromString<BackupManifest>(text)
            assertEquals(9, manifest.formatVersion)
            assertEquals("de", manifest.settings?.appLanguage)
            assertEquals("de", manifest.settings?.pdfExportLanguage)
            assertEquals(25, manifest.settings?.warningSchengenDays)
            assertEquals(14, manifest.settings?.autoBackupIntervalDays)
            assertEquals(true, manifest.settings?.autoBackupEnabled)
            assertEquals(true, manifest.settings?.trackingEnabled)
        }

        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 30)
        preferences.setDocumentRemindersEnabled(true)
        preferences.setLimitRemindersEnabled(false)
        preferences.setAutoBackupEnabled(false)
        preferences.setAutoBackupIntervalDays(7)
        preferences.setPdfExportLanguage(PdfExportLanguage.ENGLISH)
        tracking.set(false)
        appLanguage.tag = "en"

        assertTrue(controller.import(uri).isSuccess)

        assertEquals(25, preferences.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))
        assertFalse(preferences.documentRemindersEnabled.value)
        assertTrue(preferences.limitRemindersEnabled.value)
        assertTrue(preferences.autoBackupEnabled.value)
        assertEquals(14, preferences.autoBackupIntervalDays.value)
        assertEquals(PdfExportLanguage.GERMAN, preferences.pdfExportLanguage.value)
        assertTrue(tracking.isTracking.value)
        assertEquals("de", appLanguage.tag)
    }

    private fun controller(
        preferences: AndroidUserPreferences,
        settings: AndroidBackupSettingsStore,
    ): BackupController {
        val db = database.database
        val crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        val stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, Clock.System)
        val pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        val chain = SqlDelightPingChainRepository(db, Dispatchers.Unconfined)
        val plannedTrips = SqlDelightPlannedTripRepository(db, Dispatchers.Unconfined, Clock.System)
        return BackupController(
            context = context,
            contentResolver = context.contentResolver,
            operations = BackupOperations(
                backupBuilder = BackupBuilder(
                    stayRepository = stays,
                    evidenceRepository = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined),
                    pingRepository = pings,
                    visaRepository = SqlDelightVisaRepository(db, Dispatchers.Unconfined, Clock.System),
                    visaEvidenceRepository = SqlDelightVisaEvidenceRepository(db, Dispatchers.Unconfined),
                    personalDocumentRepository = SqlDelightPersonalDocumentRepository(
                        db, Dispatchers.Unconfined, Clock.System,
                    ),
                    personalDocumentEvidenceRepository = SqlDelightPersonalDocumentEvidenceRepository(
                        db, Dispatchers.Unconfined,
                    ),
                    crossingsRepository = crossings,
                    chainRepository = chain,
                    plannedTripRepository = plannedTrips,
                    clock = Clock.System,
                ),
                backupRestorer = BackupRestorer(
                    stayRepository = stays,
                    evidenceRepository = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined),
                    pingRepository = pings,
                    visaRepository = SqlDelightVisaRepository(db, Dispatchers.Unconfined, Clock.System),
                    visaEvidenceRepository = SqlDelightVisaEvidenceRepository(db, Dispatchers.Unconfined),
                    personalDocumentRepository = SqlDelightPersonalDocumentRepository(
                        db, Dispatchers.Unconfined, Clock.System,
                    ),
                    personalDocumentEvidenceRepository = SqlDelightPersonalDocumentEvidenceRepository(
                        db, Dispatchers.Unconfined,
                    ),
                    crossingsRepository = crossings,
                    chainRepository = chain,
                    plannedTripRepository = plannedTrips,
                ),
                inspectBackup = InspectBackup(com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher()),
                evidenceFileStore = EvidenceFileStore(context),
                backupSettings = settings,
            ),
            userPreferences = preferences,
            reminderStores = ReminderStoresCleanup(
                visaReminderStore = SharedPrefsVisaReminderStore(context),
                documentReminderStore = SharedPrefsDocumentReminderStore(context),
                tripVisaReminderStore = SharedPrefsTripVisaReminderStore(context),
                limitReminderStore = SharedPrefsLimitReminderStore(context),
            ),
            clock = Clock.System,
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    private class FakeTracking(enabled: Boolean) : TrackingController {
        private val _isTracking = MutableStateFlow(enabled)
        override val isTracking: StateFlow<Boolean> = _isTracking
        override fun start() {
            _isTracking.value = true
        }
        override fun stop() {
            _isTracking.value = false
        }
        fun set(enabled: Boolean) {
            _isTracking.value = enabled
        }
    }

    private class FakeAppLanguage(var tag: String?) : AppLanguagePreference {
        override fun current(): String? = tag
        override fun setLanguageTag(languageTag: String) {
            tag = languageTag
        }
    }
}
