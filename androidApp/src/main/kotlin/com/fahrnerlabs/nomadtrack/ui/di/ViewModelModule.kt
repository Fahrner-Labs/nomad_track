package com.fahrnerlabs.nomadtrack.ui.di

import com.fahrnerlabs.nomadtrack.ui.viewmodel.BottomNavBadgesViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.CountryDetailViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewSources
import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.ProfileViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.StatsViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.StaysViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.VisasViewModel
import com.fahrnerlabs.nomadtrack.ui.viewmodel.WeakDaysViewModel
import org.koin.dsl.module

val viewModelModule = module {
    factory {
        OverviewViewModel(
            OverviewSources(get(), get(), get(), get(), get(), get()),
            get(), get(), get(), get(), get(), get(),
        )
    }
    factory { StaysViewModel(get(), get(), get(), get(), get()) }
    factory { StatsViewModel(get(), get(), get(), get(), get()) }
    factory { VisasViewModel(get(), get(), get(), get(), get(), get()) }
    factory { ProfileViewModel(get(), get(), get(), get()) }
    factory { BottomNavBadgesViewModel(get(), get(), get()) }
    factory { (countryCode: String) ->
        CountryDetailViewModel(countryCode, get(), get(), get(), get(), get(), get())
    }
    factory { WeakDaysViewModel(get(), get(), get(), get()) }
}
