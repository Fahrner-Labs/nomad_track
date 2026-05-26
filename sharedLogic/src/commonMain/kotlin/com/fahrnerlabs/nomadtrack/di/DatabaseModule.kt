package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.database.NomadTrackDatabase
import com.fahrnerlabs.nomadtrack.data.database.createDatabase
import org.koin.dsl.module

val databaseModule = module {
    single<NomadTrackDatabase> { createDatabase(get()) }
}
