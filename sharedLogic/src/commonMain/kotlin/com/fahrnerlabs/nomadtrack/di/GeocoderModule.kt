package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.geocoding.PolygonReverseGeocoder
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import org.koin.dsl.module

val geocoderModule = module {
    single<ReverseGeocoder> { PolygonReverseGeocoder(loader = get()) }
}
