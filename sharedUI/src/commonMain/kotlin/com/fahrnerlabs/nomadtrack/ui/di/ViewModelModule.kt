package com.fahrnerlabs.nomadtrack.ui.di

import com.fahrnerlabs.nomadtrack.ui.viewmodel.OverviewViewModel
import org.koin.dsl.module

val viewModelModule = module {
    factory { OverviewViewModel(get(), get(), get()) }
}
