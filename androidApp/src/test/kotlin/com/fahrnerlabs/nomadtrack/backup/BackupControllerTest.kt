package com.fahrnerlabs.nomadtrack.backup

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fahrnerlabs.nomadtrack.data.database.InMemoryDatabase
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightBackupRestoreTransaction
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
import com.fahrnerlabs.nomadtrack.domain.backup.BACKUP_FORMAT_VERSION
import com.fahrnerlabs.nomadtrack.domain.backup.BackupBuilder
import com.fahrnerlabs.nomadtrack.domain.backup.BackupFailure
import com.fahrnerlabs.nomadtrack.domain.backup.BackupManifest
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestorer
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestoreTransaction
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestoreTransactionScope
import com.fahrnerlabs.nomadtrack.domain.backup.InspectBackup
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.model.CrossingSource
import com.fahrnerlabs.nomadtrack.domain.model.EvidenceType
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.ObserveCitizenships
import com.fahrnerlabs.nomadtrack.domain.model.PersonalDocumentType
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.model.PlannedTripStatus
import com.fahrnerlabs.nomadtrack.domain.model.VisaScope
import com.fahrnerlabs.nomadtrack.domain.model.VisaType
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKind
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderKeys
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStepKind
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForDocumentExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForLimitRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForTripVisaRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import com.fahrnerlabs.nomadtrack.domain.usecase.computePeriodStats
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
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
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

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
        clearPrefs()
        database = InMemoryDatabase(context)
        file = File(context.cacheDir, "controller-test-${System.nanoTime()}.zip")
    }

    @After
    fun tearDown() {
        database.close()
        file.delete()
        clearPrefs()
    }

    private fun clearPrefs() {
        listOf(
            "nomadtrack_user",
            "limit_reminders",
            "visa_reminders",
            "document_reminders",
            "trip_visa_reminders",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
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
        preferences.setHomeCountryCode("DE")
        preferences.setTaxYearStartMonth(4)
        preferences.setUseSimplifiedProjection(false)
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
            assertEquals("DE", manifest.settings?.homeCountryCode)
            assertEquals(true, manifest.settings?.homeCountryCodePresent)
            assertEquals(4, manifest.settings?.taxYearStartMonth)
            assertEquals(false, manifest.settings?.useSimplifiedProjection)
        }

        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 30)
        preferences.setDocumentRemindersEnabled(true)
        preferences.setLimitRemindersEnabled(false)
        preferences.setAutoBackupEnabled(false)
        preferences.setAutoBackupIntervalDays(7)
        preferences.setPdfExportLanguage(PdfExportLanguage.ENGLISH)
        preferences.setHomeCountryCode(null)
        preferences.setTaxYearStartMonth(1)
        preferences.setUseSimplifiedProjection(true)
        tracking.set(false)
        appLanguage.tag = "en"

        assertTrue(controller.import(uri).isSuccess)

        assertEquals(25, preferences.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))
        assertFalse(preferences.documentRemindersEnabled.value)
        assertTrue(preferences.limitRemindersEnabled.value)
        assertTrue(preferences.autoBackupEnabled.value)
        assertEquals(14, preferences.autoBackupIntervalDays.value)
        assertEquals(PdfExportLanguage.GERMAN, preferences.pdfExportLanguage.value)
        assertFalse(tracking.isTracking.value)
        assertEquals("de", appLanguage.tag)
        assertEquals("DE", preferences.homeCountryCode.value)
        assertEquals(4, preferences.taxYearStartMonth.value)
        assertFalse(preferences.useSimplifiedProjection.value)
    }

    @Test
    fun restoreWithNonDefaultTaxYearStartMonthKeepsTodayAndStatsCounts() = runBlocking {
        val now = Instant.parse("2026-12-14T12:00:00Z")
        val clock = MutableClock(now)
        val preferences = AndroidUserPreferences(context)
        val settings = AndroidBackupSettingsStore(preferences, FakeTracking(false), FakeAppLanguage(null))
        val harness = Harness(preferences, settings, clock)
        val baseline = Instant.parse("2026-03-01T00:00:00Z")
        val toThailand = Instant.parse("2026-06-01T00:00:00Z")
        val backToGermany = Instant.parse("2026-09-01T00:00:00Z")
        harness.crossings.insert(
            departureAt = baseline,
            arrivalAt = baseline,
            fromCountryCode = null,
            toCountryCode = "DE",
            source = CrossingSource.BASELINE,
            createdAt = baseline,
        )
        harness.crossings.insert(
            departureAt = toThailand,
            arrivalAt = toThailand,
            fromCountryCode = "DE",
            toCountryCode = "TH",
            source = CrossingSource.MANUAL,
            createdAt = toThailand,
        )
        harness.crossings.insert(
            departureAt = backToGermany,
            arrivalAt = backToGermany,
            fromCountryCode = "TH",
            toCountryCode = "DE",
            source = CrossingSource.MANUAL,
            createdAt = backToGermany,
        )
        preferences.setTaxYearStartMonth(4)

        val staysBefore = harness.stays.getAll()
        val todayBefore = computePeriodStats(
            stays = staysBefore,
            taxYearStartMonth = preferences.taxYearStartMonth.value,
            now = now,
            todayZone = TimeZone.UTC,
        )
        val januaryCounts = computePeriodStats(
            stays = staysBefore,
            taxYearStartMonth = 1,
            now = now,
            todayZone = TimeZone.UTC,
        ).daysByCountry
        assertTrue(todayBefore.daysByCountry != januaryCounts)

        val uri = Uri.fromFile(file)
        assertTrue(harness.controller.export(uri).isSuccess)

        clearPrefs()
        val resetPreferences = AndroidUserPreferences(context)
        val resetSettings = AndroidBackupSettingsStore(
            resetPreferences,
            FakeTracking(false),
            FakeAppLanguage(null),
        )
        val resetHarness = Harness(resetPreferences, resetSettings, clock)
        assertEquals(1, resetPreferences.taxYearStartMonth.value)

        assertTrue(resetHarness.controller.import(uri).isSuccess)
        assertEquals(4, resetPreferences.taxYearStartMonth.value)

        val todayAfter = computePeriodStats(
            stays = resetHarness.stays.getAll(),
            taxYearStartMonth = resetPreferences.taxYearStartMonth.value,
            now = now,
            todayZone = TimeZone.UTC,
        )
        assertEquals(todayBefore.window, todayAfter.window)
        assertEquals(todayBefore.daysByCountry, todayAfter.daysByCountry)
        assertEquals(todayBefore.schengenDays, todayAfter.schengenDays)
        assertEquals(todayBefore.schengenReentry, todayAfter.schengenReentry)
    }

    @Test
    fun restoredEvidenceFilesArePromotedOnlyAfterTheRestoreCommits() = runBlocking {
        val clock = MutableClock(Instant.parse("2026-12-14T12:00:00Z"))
        val preferences = AndroidUserPreferences(context)
        val settings = AndroidBackupSettingsStore(preferences, FakeTracking(false), FakeAppLanguage(null))
        val harness = Harness(preferences, settings, clock)
        val source = File(context.filesDir, "evidence/1/photo.jpg").apply {
            parentFile?.mkdirs()
            writeText("scan")
        }
        harness.evidence.insert(
            type = EvidenceType.VISUAL,
            filePath = "evidence/1/photo.jpg",
            createdAt = clock.now,
            countryCode = "US",
        )
        val uri = Uri.fromFile(file)
        assertTrue(harness.controller.export(uri).isSuccess)

        assertTrue(harness.controller.import(uri).isSuccess)

        val restored = harness.evidence.getAll().single()
        val restoredFile = File(context.filesDir, restored.filePath)
        assertTrue("restored evidence file must exist", restoredFile.exists())
        assertEquals("scan", restoredFile.readText())
        assertTrue("the old evidence file is left alone", source.exists())
        assertTrue(
            "staging directories must be cleaned up",
            context.cacheDir.listFiles().orEmpty().none { it.name.startsWith("restore-staging-") },
        )
    }

    @Test
    fun failedRestoreLeavesNoStagedEvidenceFilesAndRollsBackTheDatabase() = runBlocking {
        val clock = MutableClock(Instant.parse("2026-12-14T12:00:00Z"))
        val preferences = AndroidUserPreferences(context)
        val settings = AndroidBackupSettingsStore(preferences, FakeTracking(false), FakeAppLanguage(null))
        val harness = Harness(preferences, settings, clock, failOnPings = true)
        File(context.filesDir, "evidence/1/photo.jpg").apply {
            parentFile?.mkdirs()
            writeText("old scan")
        }
        harness.evidence.insert(
            type = EvidenceType.VISUAL,
            filePath = "evidence/1/photo.jpg",
            createdAt = clock.now,
            countryCode = "US",
        )
        harness.pings.insert(
            timestamp = clock.now,
            latitude = 10.0,
            longitude = 20.0,
            accuracyMeters = 5.0,
            countryCode = "US",
            source = PingSource.GPS,
        )
        val uri = Uri.fromFile(file)
        assertTrue(harness.controller.export(uri).isSuccess)

        assertTrue(harness.controller.import(uri).isFailure)

        assertEquals(listOf("evidence/1/photo.jpg"), harness.evidence.getAll().map { it.filePath })
        assertEquals(1, harness.pings.count().toInt())
        assertTrue(
            "no evidence file may be promoted by a rolled-back restore",
            !File(context.filesDir, "evidence/0/photo.jpg").exists(),
        )
        assertTrue(
            "staging directories must be cleaned up",
            context.cacheDir.listFiles().orEmpty().none { it.name.startsWith("restore-staging-") },
        )
    }

    @Test
    fun restoreReseedsReminderMarkersSoPassedStepsDoNotRefireAndLaterStepsDo() = runBlocking {
        val now = Instant.parse("2026-12-14T12:00:00Z")
        val clock = MutableClock(now)
        val preferences = AndroidUserPreferences(context)
        val settings = AndroidBackupSettingsStore(preferences, FakeTracking(false), FakeAppLanguage(null))
        val harness = Harness(preferences, settings, clock)

        val entry = Instant.parse("2026-09-28T12:00:00Z")
        harness.crossings.insert(
            departureAt = entry,
            arrivalAt = entry,
            fromCountryCode = null,
            toCountryCode = "DE",
            source = CrossingSource.BASELINE,
            createdAt = entry,
        )
        harness.visas.insert(
            countryCode = "DE",
            type = VisaType.TOURIST,
            scope = VisaScope.SINGLE,
            documentNumber = null,
            issuedAt = null,
            validFrom = now,
            validUntil = now + 25.days,
            maxStayDays = null,
            multiEntry = true,
            notes = null,
            createdAt = now,
        )
        harness.documents.insert(
            type = PersonalDocumentType.PASSPORT,
            countryCode = "US",
            documentNumber = null,
            fullName = null,
            nationality = null,
            issuedAt = null,
            validUntil = now + 100.days,
            notes = null,
            createdAt = now,
        )
        val today = now.toLocalDateTime(TimeZone.UTC).date
        harness.plannedTrips.insert(
            countryCode = "VN",
            startDate = LocalDate.fromEpochDays(today.toEpochDays() + 45),
            endDate = LocalDate.fromEpochDays(today.toEpochDays() + 55),
            status = PlannedTripStatus.BOOKED,
            notes = null,
            createdAt = now,
        )
        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 25)

        val uri = Uri.fromFile(file)
        assertTrue(harness.controller.export(uri).isSuccess)

        // Change the lead before restore: the seed must use the restored 25-day lead.
        preferences.setWarningLead(WarningLeadKind.SCHENGEN, 18)
        clock.now = now
        assertTrue(harness.controller.import(uri).isSuccess)
        assertEquals(25, preferences.warningLeads.value.warningLead(WarningLeadKind.SCHENGEN))

        val visaId = harness.visas.getAll().single().id
        val documentId = harness.documents.getAll().single().id
        val tripId = harness.plannedTrips.getAll().single().id
        val schengenMarker = checkNotNull(harness.limitStore.marker(LimitReminderKeys.SCHENGEN))
        assertEquals(25, schengenMarker.warningLead)
        assertEquals(30, harness.visaStore.lastFiredBucket(visaId))
        assertEquals(180, harness.documentStore.lastFiredBucket(documentId))
        assertEquals(60, harness.tripStore.lastFiredBucket(tripId))

        assertTrue("passed limit step must not re-fire after restore", harness.scanLimits().isEmpty())
        assertTrue("passed visa step must not re-fire after restore", harness.scanVisas().isEmpty())
        assertTrue("passed document step must not re-fire after restore", harness.scanDocuments().isEmpty())
        assertTrue("passed trip step must not re-fire after restore", harness.scanTrips().isEmpty())

        clock.now = now + 19.days
        val limit = harness.scanLimits().single()
        assertEquals(LimitReminderKind.SCHENGEN, limit.reminder.kind)
        assertEquals(LimitReminderStepKind.REACHED, limit.reminder.stepKind)
        assertEquals(1, harness.scanVisas().size)
        assertEquals(1, harness.scanDocuments().size)
        assertEquals(1, harness.scanTrips().size)
    }

    @Test
    fun emptyArchiveIsReportedAsEmptyFile() {
        file.writeBytes(ByteArray(0))
        val failure = failureOf(Uri.fromFile(file))
        assertTrue("expected EmptyFile, got $failure", failure is BackupFailure.EmptyFile)
        assertTrue(
            "raw zip detail must be kept, got ${failure.technicalDetail}",
            failure.technicalDetail.orEmpty().contains("empty", ignoreCase = true),
        )
    }

    @Test
    fun nonZipFileIsReportedAsNotAnArchive() {
        file.writeText("not a zip archive")
        val failure = failureOf(Uri.fromFile(file))
        assertTrue("expected NotAnArchive, got $failure", failure is BackupFailure.NotAnArchive)
        assertTrue(!failure.technicalDetail.isNullOrBlank())
    }

    @Test
    fun missingFileIsReportedAsUnreadableFile() {
        val missing = File(context.cacheDir, "missing-${System.nanoTime()}.zip")
        val failure = failureOf(Uri.fromFile(missing))
        assertTrue("expected UnreadableFile, got $failure", failure is BackupFailure.UnreadableFile)
    }

    @Test
    fun zipWithoutManifestIsReportedAsMissingManifest() {
        writeZip(mapOf("other.txt" to "hello"))
        val failure = failureOf(Uri.fromFile(file))
        assertTrue("expected MissingManifest, got $failure", failure is BackupFailure.MissingManifest)
    }

    @Test
    fun malformedManifestIsReportedAsInvalidManifest() {
        writeZip(mapOf("manifest.json" to "{not-json"))
        val failure = failureOf(Uri.fromFile(file))
        assertTrue("expected InvalidManifest, got $failure", failure is BackupFailure.InvalidManifest)
        assertTrue(!failure.technicalDetail.isNullOrBlank())
    }

    @Test
    fun newerFormatIsReportedAsUnsupportedFormatWithBothVersions() {
        writeZip(
            mapOf(
                "manifest.json" to """
                    {"format_version":99,"exported_at":0,"stays":[],"evidence":[],"pings":[]}
                """.trimIndent(),
            ),
        )
        val result = runBlocking { inspectionController().inspect(Uri.fromFile(file)) }
        val inspection = result.getOrThrow()
        val failure = inspection.failure
        assertTrue("expected UnsupportedFormat, got $failure", failure is BackupFailure.UnsupportedFormat)
        failure as BackupFailure.UnsupportedFormat
        assertEquals(99, failure.version)
        assertEquals(BACKUP_FORMAT_VERSION, failure.supportedVersion)
        assertFalse(inspection.restorable)
        assertFalse(inspection.supported)
    }

    @Test
    fun failedDryRunRestoreIsReportedAsRestoreFailed() {
        writeZip(
            mapOf(
                "manifest.json" to """
                    {
                      "format_version": 9,
                      "exported_at": 0,
                      "stays": [],
                      "evidence": [],
                      "pings": [],
                      "ping_chain": [
                        {"day_epoch":1,"digest":"a","prev_hash":"b","chain_hash":"c","ping_count":1,"sealed_at":0},
                        {"day_epoch":1,"digest":"d","prev_hash":"e","chain_hash":"f","ping_count":1,"sealed_at":0}
                      ]
                    }
                """.trimIndent(),
            ),
        )
        val inspection = runBlocking { inspectionController().inspect(Uri.fromFile(file)) }.getOrThrow()
        val failure = inspection.failure
        assertTrue("expected RestoreFailed, got $failure", failure is BackupFailure.RestoreFailed)
        assertTrue(!failure?.technicalDetail.isNullOrBlank())
        assertFalse(inspection.restorable)
    }

    private fun failureOf(uri: Uri): BackupFailure {
        val result = runBlocking { inspectionController().inspect(uri) }
        assertTrue("expected a failed inspection, got $result", result.isFailure)
        return result.exceptionOrNull()!!.toBackupFailure()
    }

    private fun inspectionController(): BackupController {
        val preferences = AndroidUserPreferences(context)
        val settings = AndroidBackupSettingsStore(preferences, FakeTracking(false), FakeAppLanguage(null))
        return Harness(preferences, settings, Clock.System).controller
    }

    private fun writeZip(entries: Map<String, String>) {
        ZipOutputStream(file.outputStream()).use { zip ->
            for ((name, content) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    private inner class Harness(
        preferences: AndroidUserPreferences,
        settings: AndroidBackupSettingsStore,
        clock: Clock,
        failOnPings: Boolean = false,
    ) {
        private val db = database.database
        val crossings = SqlDelightBorderCrossingRepository(db, Dispatchers.Unconfined)
        val stays = SqlDelightCountryStayRepository(db, crossings, Dispatchers.Unconfined, clock)
        val evidence = SqlDelightEvidenceRepository(db, Dispatchers.Unconfined)
        val pings = SqlDelightLocationPingRepository(db, Dispatchers.Unconfined)
        private val chain = SqlDelightPingChainRepository(db, Dispatchers.Unconfined)
        val visas = SqlDelightVisaRepository(db, Dispatchers.Unconfined, clock)
        private val visaEvidence = SqlDelightVisaEvidenceRepository(db, Dispatchers.Unconfined)
        val documents = SqlDelightPersonalDocumentRepository(db, Dispatchers.Unconfined, clock)
        private val documentEvidence = SqlDelightPersonalDocumentEvidenceRepository(db, Dispatchers.Unconfined)
        val plannedTrips = SqlDelightPlannedTripRepository(db, Dispatchers.Unconfined, clock)
        val visaStore = SharedPrefsVisaReminderStore(context)
        val documentStore = SharedPrefsDocumentReminderStore(context)
        val tripStore = SharedPrefsTripVisaReminderStore(context)
        val limitStore = SharedPrefsLimitReminderStore(context)
        private val citizenships = ObserveCitizenships(documents, clock)
        private val limitScanner = ScanForLimitRemindersUseCase(
            stayRepository = stays,
            visaRepository = visas,
            observeCitizenships = citizenships,
            store = limitStore,
            config = {
                LimitReminderConfig(
                    taxYearStartMonth = preferences.taxYearStartMonth.value,
                    thresholds = preferences.warningLeads.value,
                )
            },
            clock = clock,
            timeZone = { TimeZone.UTC },
        )
        private val visaScanner = ScanForExpiryRemindersUseCase(
            visaRepository = visas,
            store = visaStore,
            clock = clock,
            timeZone = { TimeZone.UTC },
            thresholds = { preferences.warningLeads.value },
            context = com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentContextLoaders(
                openStayCountry = { stays.getAll().firstOrNull { it.exitAt == null }?.countryCode },
                plannedTrips = { plannedTrips.getAll() },
                personalDocuments = { documents.getAll() },
            ),
        )
        private val documentScanner = ScanForDocumentExpiryRemindersUseCase(
            documentRepository = documents,
            store = documentStore,
            clock = clock,
            timeZone = { TimeZone.UTC },
            context = com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentContextLoaders(
                openStayCountry = { stays.getAll().firstOrNull { it.exitAt == null }?.countryCode },
                plannedTrips = { plannedTrips.getAll() },
                visas = { visas.getAll() },
            ),
        )
        private val tripScanner = ScanForTripVisaRemindersUseCase(
            plannedTripRepository = plannedTrips,
            visaRepository = visas,
            observeCitizenships = citizenships,
            store = tripStore,
            clock = clock,
            timeZone = { TimeZone.UTC },
        )

        val controller = BackupController(
            context = context,
            contentResolver = context.contentResolver,
            operations = BackupOperations(
                backupBuilder = BackupBuilder(
                    stayRepository = stays,
                    evidenceRepository = evidence,
                    pingRepository = pings,
                    visaRepository = visas,
                    visaEvidenceRepository = visaEvidence,
                    personalDocumentRepository = documents,
                    personalDocumentEvidenceRepository = documentEvidence,
                    crossingsRepository = crossings,
                    chainRepository = chain,
                    plannedTripRepository = plannedTrips,
                    clock = clock,
                ),
                backupRestorer = BackupRestorer(restoreTransaction(failOnPings, clock)),
                inspectBackup = InspectBackup(com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher()),
                evidenceFileStore = EvidenceFileStore(context),
                backupSettings = settings,
            ),
            userPreferences = preferences,
            reminderReseeder = ReminderReseeder(
                stores = ReminderStores(
                    visaReminderStore = visaStore,
                    documentReminderStore = documentStore,
                    tripVisaReminderStore = tripStore,
                    limitReminderStore = limitStore,
                ),
                scanForLimitReminders = limitScanner,
                scanForExpiryReminders = visaScanner,
                scanForDocumentExpiryReminders = documentScanner,
                scanForTripVisaReminders = tripScanner,
            ),
            clock = clock,
            ioDispatcher = Dispatchers.Unconfined,
        )

        private fun restoreTransaction(failOnPings: Boolean, clock: Clock): BackupRestoreTransaction {
            val real = SqlDelightBackupRestoreTransaction(db, Dispatchers.Unconfined, clock)
            if (!failOnPings) return real
            return object : BackupRestoreTransaction {
                override suspend fun <T> run(block: BackupRestoreTransactionScope.() -> T): T =
                    real.run {
                        val proxy = object : BackupRestoreTransactionScope by this {
                            override fun insertPings(pings: List<LocationPing>) {
                                error("disk full")
                            }
                        }
                        proxy.block()
                    }
            }
        }

        suspend fun scanLimits() = limitScanner()
        suspend fun scanVisas() = visaScanner()
        suspend fun scanDocuments() = documentScanner()
        suspend fun scanTrips() = tripScanner()
    }

    private fun controller(
        preferences: AndroidUserPreferences,
        settings: AndroidBackupSettingsStore,
    ): BackupController {
        return Harness(preferences, settings, Clock.System).controller
    }

    private class MutableClock(var now: Instant) : Clock {
        override fun now(): Instant = now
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
