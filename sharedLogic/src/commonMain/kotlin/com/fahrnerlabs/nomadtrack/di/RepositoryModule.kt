package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightCountryStayRepository
import com.fahrnerlabs.nomadtrack.data.repository.SqlDelightLocationPingRepository
import com.fahrnerlabs.nomadtrack.data.seed.SampleDataSeeder
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import org.koin.dsl.module

val repositoryModule = module {
    single<CountryStayRepository> { SqlDelightCountryStayRepository(get()) }
    single<LocationPingRepository> { SqlDelightLocationPingRepository(get()) }
    single { SampleDataSeeder(get()) }
}
