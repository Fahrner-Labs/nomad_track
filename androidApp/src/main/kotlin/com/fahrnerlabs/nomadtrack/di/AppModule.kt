package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.geocoding.CountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.evidence.EvidenceFileStore
import com.fahrnerlabs.nomadtrack.export.StayCsvExportController
import com.fahrnerlabs.nomadtrack.export.StayPdfExportController
import com.fahrnerlabs.nomadtrack.geocoding.AssetCountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.tracking.AndroidTrackingController
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.viewmodel.DiagnosticsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.StayDetailViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single { TrackingPreferences(androidContext()) }
    single<TrackingController> { AndroidTrackingController(androidContext(), get()) }
    single<CountryBoundaryLoader> { AssetCountryBoundaryLoader(androidContext()) }
    single { StayCsvExportController(get(), androidContext().contentResolver) }
    single { StayPdfExportController(get(), androidContext().contentResolver) }
    single { EvidenceFileStore(androidContext()) }
    factory { SettingsViewModel(get(), get(), get()) }
    factory { DiagnosticsViewModel(get()) }
    factory { (stayId: Long) -> StayDetailViewModel(stayId, get(), get(), get()) }
}
