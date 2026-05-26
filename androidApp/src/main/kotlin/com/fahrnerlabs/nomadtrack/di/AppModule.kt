package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.geocoding.CountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.domain.tracking.TrackingController
import com.fahrnerlabs.nomadtrack.geocoding.AssetCountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.tracking.AndroidTrackingController
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.viewmodel.DiagnosticsViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val appModule = module {
    single { TrackingPreferences(androidContext()) }
    single<TrackingController> { AndroidTrackingController(androidContext(), get()) }
    single<CountryBoundaryLoader> { AssetCountryBoundaryLoader(androidContext()) }
    factory { SettingsViewModel(get()) }
    factory { DiagnosticsViewModel(get()) }
}
