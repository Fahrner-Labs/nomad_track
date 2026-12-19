package com.fahrnerlabs.nomadtrack.domain.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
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
import com.fahrnerlabs.nomadtrack.domain.export.PdfExportLanguage
import com.fahrnerlabs.nomadtrack.domain.usecase.WarningLeadKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class BackupSettingsBackupTest {

    private val fixedClock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(day(400))
    }

    private class Db {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
            it.execute(null, "PRAGMA foreign_keys=ON", 0)
            NomadTrackDatabase.Schema.create(it)
        }
        val database = NomadTrackDatabase(driver)
    }

    private data class Repos(
        val database: NomadTrackDatabase,
        val crossings: SqlDelightBorderCrossingRepository,
        val stays: SqlDelightCountryStayRepository,
        val evidence: SqlDelightEvidenceRepository,
        val pings: SqlDelightLocationPingRepository,
        val visas: SqlDelightVisaRepository,
        val visaEvidence: SqlDelightVisaEvidenceRepository,
        val documents: SqlDelightPersonalDocumentRepository,
        val documentEvidence: SqlDelightPersonalDocumentEvidenceRepository,
        val chain: SqlDelightPingChainRepository,
        val plannedTrips: SqlDelightPlannedTripRepository,
    )

    private fun repos(db: Db): Repos {
        val crossings = SqlDelightBorderCrossingRepository(db.database, Dispatchers.Unconfined)
        return Repos(
            database = db.database,
            crossings = crossings,
            stays = SqlDelightCountryStayRepository(db.database, crossings, Dispatchers.Unconfined, fixedClock),
            evidence = SqlDelightEvidenceRepository(db.database, Dispatchers.Unconfined),
            pings = SqlDelightLocationPingRepository(db.database, Dispatchers.Unconfined),
            visas = SqlDelightVisaRepository(db.database, Dispatchers.Unconfined, fixedClock),
            visaEvidence = SqlDelightVisaEvidenceRepository(db.database, Dispatchers.Unconfined),
            documents = SqlDelightPersonalDocumentRepository(db.database, Dispatchers.Unconfined, fixedClock),
            documentEvidence = SqlDelightPersonalDocumentEvidenceRepository(db.database, Dispatchers.Unconfined),
            chain = SqlDelightPingChainRepository(db.database, Dispatchers.Unconfined),
            plannedTrips = SqlDelightPlannedTripRepository(db.database, Dispatchers.Unconfined, fixedClock),
        )
    }

    private fun builder(r: Repos) = BackupBuilder(
        stayRepository = r.stays,
        evidenceRepository = r.evidence,
        pingRepository = r.pings,
        visaRepository = r.visas,
        visaEvidenceRepository = r.visaEvidence,
        personalDocumentRepository = r.documents,
        personalDocumentEvidenceRepository = r.documentEvidence,
        crossingsRepository = r.crossings,
        chainRepository = r.chain,
        plannedTripRepository = r.plannedTrips,
        clock = fixedClock,
    )

    private fun restorer(r: Repos) = BackupRestorer(
        SqlDelightBackupRestoreTransaction(r.database, Dispatchers.Unconfined, fixedClock),
    )

    private val openDbs = mutableListOf<Db>()
    private fun newDb(): Db = Db().also(openDbs::add)

    @After
    fun teardown() {
        openDbs.forEach { it.driver.close() }
    }

    private val inspector = InspectBackup(com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher())

    @Test
    fun format9RoundTripsPortableUserSettings() = runBlocking {
        val sourceSettings = BackupSettings(
            appLanguage = "de",
            pdfExportLanguage = "de",
            warningSchengenDays = 25,
            warningTaxDays = 20,
            warningStayPermissionPercent = 40,
            warningPassportDays = 120,
            warningResidencePermitDays = 100,
            warningOtherDocumentDays = 150,
            documentRemindersEnabled = false,
            visaRemindersEnabled = false,
            tripVisaRemindersEnabled = false,
            limitRemindersEnabled = true,
            autoBackupEnabled = true,
            autoBackupIntervalDays = 14,
            trackingEnabled = true,
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        val sourceStore = FakeBackupSettings(sourceSettings)
        val manifest = builder(repos(newDb())).build(settings = sourceStore.snapshot())
        assertEquals(9, manifest.formatVersion)
        assertEquals(sourceSettings, manifest.settings)

        val targetStore = FakeBackupSettings()
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(targetStore)
        assertEquals(sourceSettings, targetStore.snapshot())
    }

    @Test
    fun preV9ManifestsLeaveSettingsUntouched() = runBlocking {
        val existing = BackupSettings(
            appLanguage = "en",
            pdfExportLanguage = "en",
            warningSchengenDays = 30,
            documentRemindersEnabled = true,
            autoBackupEnabled = false,
            autoBackupIntervalDays = 7,
            trackingEnabled = false,
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        val target = FakeBackupSettings(existing)
        val v8 = BackupManifest(
            formatVersion = 8,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
        )
        restorer(repos(newDb())).restore(
            manifest = v8,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        v8.applySettingsTo(target)
        assertEquals(existing, target.snapshot())

        val v8WithBlock = v8.copy(settings = BackupSettings(autoBackupEnabled = true))
        restorer(repos(newDb())).restore(
            manifest = v8WithBlock,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        v8WithBlock.applySettingsTo(target)
        assertEquals(existing, target.snapshot())
    }

    @Test
    fun v9PartialSettingsBlockOnlyAppliesPresentKeys() = runBlocking {
        val existing = BackupSettings(
            appLanguage = "de",
            pdfExportLanguage = "de",
            warningSchengenDays = 30,
            warningTaxDays = 20,
            documentRemindersEnabled = true,
            autoBackupEnabled = false,
            autoBackupIntervalDays = 7,
            trackingEnabled = true,
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        val target = FakeBackupSettings(existing)
        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            settings = BackupSettings(
                warningSchengenDays = 25,
                documentRemindersEnabled = false,
                taxYearStartMonth = 7,
                useSimplifiedProjection = true,
            ),
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(
            existing.copy(
                warningSchengenDays = 25,
                documentRemindersEnabled = false,
                taxYearStartMonth = 7,
                useSimplifiedProjection = true,
            ),
            target.snapshot(),
        )
    }

    @Test
    fun v9PartialSettingsBlockLeavesAbsentHomeCountryUntouched() = runBlocking {
        val existing = BackupSettings(
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        val target = FakeBackupSettings(existing)
        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            settings = BackupSettings(autoBackupEnabled = true),
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(
            existing.copy(autoBackupEnabled = true),
            target.snapshot(),
        )
    }

    @Test
    fun v9SettingsBlockIgnoresOutOfRangeAndUnknownValuesPerKey() = runBlocking {
        val existing = BackupSettings(
            appLanguage = "de",
            pdfExportLanguage = "de",
            warningSchengenDays = 30,
            warningTaxDays = 20,
            warningStayPermissionPercent = 40,
            warningPassportDays = 120,
            warningResidencePermitDays = 100,
            warningOtherDocumentDays = 150,
            documentRemindersEnabled = true,
            visaRemindersEnabled = true,
            tripVisaRemindersEnabled = true,
            limitRemindersEnabled = false,
            autoBackupEnabled = false,
            autoBackupIntervalDays = 7,
            trackingEnabled = true,
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        val target = FakeBackupSettings(existing)
        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            settings = BackupSettings(
                appLanguage = "fr",
                pdfExportLanguage = "fr",
                warningSchengenDays = 46,
                warningTaxDays = 4,
                warningStayPermissionPercent = 51,
                warningPassportDays = 59,
                warningResidencePermitDays = 366,
                warningOtherDocumentDays = 10,
                documentRemindersEnabled = false,
                autoBackupEnabled = true,
                autoBackupIntervalDays = 91,
                limitRemindersEnabled = true,
                homeCountryCode = "ZZ",
                homeCountryCodePresent = true,
                taxYearStartMonth = 13,
            ),
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(
            existing.copy(
                documentRemindersEnabled = false,
                limitRemindersEnabled = true,
                autoBackupEnabled = true,
            ),
            target.snapshot(),
        )
    }

    @Test
    fun v9SettingsIgnoreMonthZeroAndMonthThirteen() = runBlocking {
        for (month in listOf(0, 13)) {
            val existing = BackupSettings(taxYearStartMonth = 4)
            val target = FakeBackupSettings(existing)
            val manifest = BackupManifest(
                formatVersion = 9,
                exportedAtEpochMs = day(100),
                stays = emptyList(),
                evidence = emptyList(),
                pings = emptyList(),
                settings = BackupSettings(taxYearStartMonth = month),
            )
            restorer(repos(newDb())).restore(
                manifest = manifest,
                stayEvidenceFileResolver = { _, b -> b.filePath },
                visaEvidenceFileResolver = { _, b -> b.filePath },
                personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
            )
            manifest.applySettingsTo(target)
            assertEquals(existing, target.snapshot())
        }
    }

    @Test
    fun v9SettingsExplicitNullHomeCountryClearsIt() = runBlocking {
        val existing = BackupSettings(
            homeCountryCode = "DE",
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
        )
        val target = FakeBackupSettings(existing)
        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            settings = BackupSettings(
                homeCountryCode = null,
                homeCountryCodePresent = true,
            ),
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(
            existing.copy(homeCountryCode = null, homeCountryCodePresent = true),
            target.snapshot(),
        )
    }

    @Test
    fun v9SettingsAcceptNumericSelectorRangeEndpoints() = runBlocking {
        val settings = BackupSettings(
            warningSchengenDays = 45,
            warningTaxDays = 5,
            warningStayPermissionPercent = 50,
            warningPassportDays = 60,
            warningResidencePermitDays = 365,
            warningOtherDocumentDays = 60,
            autoBackupIntervalDays = 90,
            homeCountryCode = "DE",
            taxYearStartMonth = 12,
            useSimplifiedProjection = false,
        )
        val target = FakeBackupSettings()
        val manifest = BackupManifest(
            formatVersion = 9,
            exportedAtEpochMs = day(100),
            stays = emptyList(),
            evidence = emptyList(),
            pings = emptyList(),
            settings = settings,
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(settings, target.snapshot())
    }

    @Test
    fun v9SettingsJsonIgnoresUnknownKeysAndMalformedValuesPerKey() = runBlocking {
        val json = Json { prettyPrint = true; encodeDefaults = true }
        val raw = """
            {
              "format_version": 9,
              "exported_at": 0,
              "stays": [],
              "evidence": [],
              "pings": [],
              "settings": {
                "unknown_future_setting": "x",
                "warning_schengen_days": "25",
                "warning_tax_days": 20,
                "document_reminders_enabled": "false",
                "limit_reminders_enabled": true,
                "auto_backup_interval_days": 14,
                "pdf_export_language": 7,
                "tracking_enabled": false,
                "home_country_code": 7,
                "tax_year_start_month": "4",
                "use_simplified_projection": "false"
              }
            }
        """.trimIndent()
        val manifest = json.decodeFromString<BackupManifest>(raw)
        val expected = BackupSettings(
            warningTaxDays = 20,
            limitRemindersEnabled = true,
            autoBackupIntervalDays = 14,
            trackingEnabled = false,
        )
        assertEquals(expected, manifest.settings)

        val target = FakeBackupSettings()
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(expected, target.snapshot())

        val encoded = json.encodeToString(manifest)
        assertEquals(manifest, json.decodeFromString<BackupManifest>(encoded))

        val notAnObject = json.decodeFromString<BackupManifest>(
            """
                {
                  "format_version": 9,
                  "exported_at": 0,
                  "stays": [],
                  "evidence": [],
                  "pings": [],
                  "settings": "oops"
                }
            """.trimIndent(),
        )
        val untouched = FakeBackupSettings(BackupSettings(autoBackupEnabled = true))
        restorer(repos(newDb())).restore(
            manifest = notAnObject,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        notAnObject.applySettingsTo(untouched)
        assertEquals(BackupSettings(autoBackupEnabled = true), untouched.snapshot())
    }

    @Test
    fun v9SettingsJsonRoundTripsNullHomeCountryAndNewKeys() = runBlocking {
        val json = Json { prettyPrint = true; encodeDefaults = true }
        val raw = """
            {
              "format_version": 9,
              "exported_at": 0,
              "stays": [],
              "evidence": [],
              "pings": [],
              "settings": {
                "home_country_code": null,
                "tax_year_start_month": 4,
                "use_simplified_projection": false
              }
            }
        """.trimIndent()
        val manifest = json.decodeFromString<BackupManifest>(raw)
        val expected = BackupSettings(
            homeCountryCode = null,
            homeCountryCodePresent = true,
            taxYearStartMonth = 4,
            useSimplifiedProjection = false,
        )
        assertEquals(expected, manifest.settings)
        val encoded = json.encodeToString(manifest)
        assertEquals(manifest, json.decodeFromString<BackupManifest>(encoded))

        val target = FakeBackupSettings(
            BackupSettings(homeCountryCode = "DE", homeCountryCodePresent = true),
        )
        restorer(repos(newDb())).restore(
            manifest = manifest,
            stayEvidenceFileResolver = { _, b -> b.filePath },
            visaEvidenceFileResolver = { _, b -> b.filePath },
            personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
        )
        manifest.applySettingsTo(target)
        assertEquals(expected, target.snapshot())
    }

    @Test
    fun inspectReportsWhetherSettingsAreIncluded() = runBlocking {
        val manifest = builder(repos(newDb()))
            .build(
                settings = BackupSettings(
                    autoBackupEnabled = true,
                    taxYearStartMonth = 4,
                ),
            )
        val report = inspector.inspect(manifest, newDb().database) { true }
        assertTrue(report.restorable)
        assertTrue(report.settingsIncluded)

        val v8 = manifest.copy(formatVersion = 8, settings = null)
        assertFalse(inspector.inspect(v8, newDb().database) { true }.settingsIncluded)
    }

    @Test
    fun formatVersion9IsCurrentAndNewerFormatsAreRejected() = runBlocking {
        assertEquals(9, BACKUP_FORMAT_VERSION)
        val current = builder(repos(newDb())).build()
        assertEquals(9, current.formatVersion)
        val newer = current.copy(formatVersion = 10)
        assertFalse(inspector.inspect(newer, newDb().database) { true }.supported)
        assertFailsWith<IllegalArgumentException> {
            restorer(repos(newDb())).restore(
                manifest = newer,
                stayEvidenceFileResolver = { _, b -> b.filePath },
                visaEvidenceFileResolver = { _, b -> b.filePath },
                personalDocumentEvidenceFileResolver = { _, b -> b.filePath },
            )
        }
        Unit
    }

    private class FakeBackupSettings(
        initial: BackupSettings = BackupSettings(),
    ) : BackupSettingsStore {
        private var state = initial
        override fun snapshot(): BackupSettings = state
        override fun setAppLanguage(languageTag: String) {
            state = state.copy(appLanguage = languageTag)
        }
        override fun setPdfExportLanguage(language: PdfExportLanguage) {
            state = state.copy(pdfExportLanguage = language.languageTag)
        }
        override fun setWarningLead(kind: WarningLeadKind, value: Int) {
            state = when (kind) {
                WarningLeadKind.SCHENGEN -> state.copy(warningSchengenDays = value)
                WarningLeadKind.TAX -> state.copy(warningTaxDays = value)
                WarningLeadKind.STAY_PERMISSION -> state.copy(warningStayPermissionPercent = value)
                WarningLeadKind.PASSPORT -> state.copy(warningPassportDays = value)
                WarningLeadKind.RESIDENCE_PERMIT -> state.copy(warningResidencePermitDays = value)
                WarningLeadKind.OTHER_DOCUMENT -> state.copy(warningOtherDocumentDays = value)
            }
        }
        override fun setDocumentRemindersEnabled(enabled: Boolean) {
            state = state.copy(documentRemindersEnabled = enabled)
        }
        override fun setVisaRemindersEnabled(enabled: Boolean) {
            state = state.copy(visaRemindersEnabled = enabled)
        }
        override fun setTripVisaRemindersEnabled(enabled: Boolean) {
            state = state.copy(tripVisaRemindersEnabled = enabled)
        }
        override fun setLimitRemindersEnabled(enabled: Boolean) {
            state = state.copy(limitRemindersEnabled = enabled)
        }
        override fun setAutoBackupEnabled(enabled: Boolean) {
            state = state.copy(autoBackupEnabled = enabled)
        }
        override fun setAutoBackupIntervalDays(days: Int) {
            state = state.copy(autoBackupIntervalDays = days)
        }
        override fun setTrackingEnabled(enabled: Boolean) {
            state = state.copy(trackingEnabled = enabled)
        }
        override fun setHomeCountryCode(code: String?) {
            state = state.copy(homeCountryCode = code, homeCountryCodePresent = true)
        }
        override fun setTaxYearStartMonth(month: Int) {
            state = state.copy(taxYearStartMonth = month)
        }
        override fun setUseSimplifiedProjection(enabled: Boolean) {
            state = state.copy(useSimplifiedProjection = enabled)
        }
        override fun setShow183DayOnToday(enabled: Boolean) {
            state = state.copy(show183DayOnToday = enabled)
        }
        override fun setShowSchengenOnToday(enabled: Boolean) {
            state = state.copy(showSchengenOnToday = enabled)
        }
    }

    private companion object {
        const val DAY_MS = 86_400_000L
        fun day(n: Int): Long = n * DAY_MS
    }
}
