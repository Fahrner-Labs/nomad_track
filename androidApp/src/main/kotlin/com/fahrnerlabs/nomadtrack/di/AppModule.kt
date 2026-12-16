package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.BuildConfig
import com.fahrnerlabs.nomadtrack.applock.AppLockManager
import com.fahrnerlabs.nomadtrack.applock.AppLockPreferences
import com.fahrnerlabs.nomadtrack.backup.AutoBackupScheduler
import com.fahrnerlabs.nomadtrack.backup.BackupController
import com.fahrnerlabs.nomadtrack.backup.AndroidBackupSettingsStore
import com.fahrnerlabs.nomadtrack.backup.AndroidLocaleManagerAppLanguage
import com.fahrnerlabs.nomadtrack.backup.BackupOperations
import com.fahrnerlabs.nomadtrack.backup.UserDataPresence
import com.fahrnerlabs.nomadtrack.domain.repository.BorderCrossingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PersonalDocumentRepository
import com.fahrnerlabs.nomadtrack.domain.repository.PlannedTripRepository
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import com.fahrnerlabs.nomadtrack.viewmodel.RestoreViewModel
import com.fahrnerlabs.nomadtrack.backup.ReminderReseeder
import com.fahrnerlabs.nomadtrack.backup.ReminderStores
import com.fahrnerlabs.nomadtrack.data.geocoding.CountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.backup.BackupBuilder
import com.fahrnerlabs.nomadtrack.domain.backup.BackupRestorer
import com.fahrnerlabs.nomadtrack.domain.backup.BackupSettingsStore
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import com.fahrnerlabs.nomadtrack.domain.repository.StayChangeListener
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.evidence.ExifReader
import com.fahrnerlabs.nomadtrack.logging.FileLogWriter
import com.fahrnerlabs.nomadtrack.share.ShareIntakeHolder
import com.fahrnerlabs.nomadtrack.export.PdfExportDataSources
import com.fahrnerlabs.nomadtrack.export.StayCsvExportController
import com.fahrnerlabs.nomadtrack.export.StayPdfExportController
import com.fahrnerlabs.nomadtrack.geocoding.AssetCountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.domain.usecase.ClearAllData
import com.fahrnerlabs.nomadtrack.domain.usecase.DocumentReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.ExpiredDocumentContextLoaders
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderConfig
import com.fahrnerlabs.nomadtrack.domain.usecase.LimitReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForDocumentExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForLimitRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForExpiryRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ScanForTripVisaRemindersUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.TripVisaReminderStore
import com.fahrnerlabs.nomadtrack.domain.usecase.VisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.NewCountryPromptCoordinator
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsDocumentReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsLimitReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsTripVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.SharedPrefsVisaReminderStore
import com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.tracking.AndroidTrackingController
import com.fahrnerlabs.nomadtrack.tracking.GeofenceManager
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.viewmodel.DiagnosticsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.MapViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.OnboardingViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverSources
import com.fahrnerlabs.nomadtrack.viewmodel.ShareReceiverViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.TrackingHealthViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentDetailViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PersonalDocumentEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PlannedTripEditorViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.PlannerViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.RemindersAndWarningsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.WhatIfViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.CountryDetailDataSources
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaDetailViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.VisaEditorViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single { FileLogWriter(androidContext().filesDir) }
    single { SampleDataSeeder(get(), enabled = BuildConfig.SEED_SAMPLE_DATA, clock = get()) }
    single { TrackingPreferences(androidContext()) }
    single { AppLockPreferences(androidContext()) }
    single { AppLockManager(get()) }
    single<UserPreferences> { AndroidUserPreferences(androidContext()) }
    single { GeofenceManager(androidContext(), get()) }
    single<TrackingController> { AndroidTrackingController(androidContext(), get()) }
    single<CountryBoundaryLoader> { AssetCountryBoundaryLoader(androidContext()) }
    single { StayCsvExportController(get(), androidContext().contentResolver, get(), get()) }
    single { PdfExportDataSources(get(), get(), get(), get(), get(), get()) }
    single { CountryDetailDataSources(get(), get(), get()) }
    single { StayPdfExportController(androidContext(), get(), androidContext().contentResolver, get()) }
    single { EvidenceFileStore(androidContext()) }
    single { ExifReader(androidContext()) }
    single { ShareIntakeHolder() }
    single { NewCountryPromptCoordinator(androidContext(), get(), get()) }
    single<VisaReminderStore> { SharedPrefsVisaReminderStore(androidContext()) }
    single {
        val preferences = get<UserPreferences>()
        val stays: CountryStayRepository = get()
        val trips: PlannedTripRepository = get()
        val documents: PersonalDocumentRepository = get()
        ScanForExpiryRemindersUseCase(
            visaRepository = get(),
            store = get(),
            thresholds = { preferences.warningLeads.value },
            context = ExpiredDocumentContextLoaders(
                openStayCountry = { stays.getAll().firstOrNull { it.exitAt == null }?.countryCode },
                plannedTrips = { trips.getAll() },
                personalDocuments = { documents.getAll() },
            ),
        )
    }
    single { VisaReminderTriggers(androidContext(), get()) }
    single<TripVisaReminderStore> { SharedPrefsTripVisaReminderStore(androidContext()) }
    single { ScanForTripVisaRemindersUseCase(get(), get(), get(), get()) }
    single { TripVisaReminderTriggers(androidContext(), get()) }
    single<DocumentReminderStore> { SharedPrefsDocumentReminderStore(androidContext()) }
    single {
        val stays: CountryStayRepository = get()
        val trips: PlannedTripRepository = get()
        val visas: VisaRepository = get()
        ScanForDocumentExpiryRemindersUseCase(
            documentRepository = get(),
            store = get(),
            context = ExpiredDocumentContextLoaders(
                openStayCountry = { stays.getAll().firstOrNull { it.exitAt == null }?.countryCode },
                plannedTrips = { trips.getAll() },
                visas = { visas.getAll() },
            ),
        )
    }
    single { DocumentReminderTriggers(androidContext(), get()) }
    single<LimitReminderStore> { SharedPrefsLimitReminderStore(androidContext()) }
    single {
        val preferences = get<UserPreferences>()
        ScanForLimitRemindersUseCase(
            stayRepository = get(),
            visaRepository = get(),
            observeCitizenships = get(),
            store = get(),
            config = {
                LimitReminderConfig(
                    taxYearStartMonth = preferences.taxYearStartMonth.value,
                    thresholds = preferences.warningLeads.value,
                )
            },
        )
    }
    single { LimitReminderTriggers(androidContext(), get()) }
    single<StayChangeListener> { get<LimitReminderTriggers>() }
    single { BackupBuilder(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    single { BackupRestorer(get()) }
    single<BackupSettingsStore> {
        AndroidBackupSettingsStore(
            userPreferences = get(),
            trackingController = get(),
            appLanguage = AndroidLocaleManagerAppLanguage(androidContext()),
        )
    }
    single {
        BackupController(
            context = androidContext(),
            contentResolver = androidContext().contentResolver,
            operations = BackupOperations(
                backupBuilder = get(),
                backupRestorer = get(),
                inspectBackup = get(),
                evidenceFileStore = get(),
                backupSettings = get(),
            ),
            userPreferences = get(),
            reminderReseeder = ReminderReseeder(
                stores = ReminderStores(
                    visaReminderStore = get(),
                    documentReminderStore = get(),
                    tripVisaReminderStore = get(),
                    limitReminderStore = get(),
                ),
                scanForLimitReminders = get(),
                scanForExpiryReminders = get(),
                scanForDocumentExpiryReminders = get(),
                scanForTripVisaReminders = get(),
            ),
        )
    }
    single<UserDataPresence> {
        val stays: CountryStayRepository = get()
        val crossings: BorderCrossingRepository = get()
        val pings: LocationPingRepository = get()
        val visas: VisaRepository = get()
        val documents: PersonalDocumentRepository = get()
        val trips: PlannedTripRepository = get()
        UserDataPresence {
            stays.count() > 0 ||
                crossings.count() > 0 ||
                pings.count() > 0 ||
                visas.count() > 0 ||
                documents.count() > 0 ||
                trips.count() > 0
        }
    }
    single { AutoBackupScheduler(context = androidContext(), userPreferences = get()) }
    single { ClearAllData(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    factory { SettingsViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    factory { RemindersAndWarningsViewModel(get()) }
    factory { DiagnosticsViewModel(get()) }
    factory { TrackingHealthViewModel(get(), get(), get(), get(), get()) }
    factory { MapViewModel(get(), get(), get()) }
    factory { (stayId: Long) ->
        StayDetailViewModel(stayId, get(), get(), get(), get(), get(), get(), get(), get(), get())
    }
    factory { (visaId: Long?, initialCountryCode: String?) ->
        VisaEditorViewModel(visaId, initialCountryCode, get(), get(), get())
    }
    factory { (visaId: Long) -> VisaDetailViewModel(visaId, get(), get(), get(), get(), get()) }
    factory { (documentId: Long?) ->
        PersonalDocumentEditorViewModel(documentId, get(), get())
    }
    factory { (documentId: Long) ->
        PersonalDocumentDetailViewModel(documentId, get(), get(), get(), get(), get())
    }
    factory {
        ShareReceiverViewModel(
            sources = ShareReceiverSources(get(), get(), get(), get(), get(), get()),
            evidenceFileStore = get(),
            exifReader = get(),
            reverseGeocoder = get(),
        )
    }
    factory { OnboardingViewModel(androidContext(), get(), get(), get(), get()) }
    factory {
        RestoreViewModel(
            backup = get<BackupController>(),
            userDataPresence = get(),
            fileNameOf = { uri -> restoreFileName(androidContext(), uri).orEmpty() },
        )
    }
    factory { PlannerViewModel(get(), get(), get(), get(), get(), get()) }
    factory { (tripId: Long?) ->
        PlannedTripEditorViewModel(tripId, get(), get(), get(), get(), get(), get())
    }
    factory { WhatIfViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}

private fun restoreFileName(context: android.content.Context, uri: android.net.Uri): String? {
    if (uri.scheme == "content") {
        val fromProvider = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            }
        }.getOrNull()
        if (!fromProvider.isNullOrBlank()) return fromProvider
    }
    return uri.lastPathSegment?.substringAfterLast('/')
}
