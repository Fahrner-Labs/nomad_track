package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.database.AndroidDatabaseDriverFactory
import com.fahrnerlabs.nomadtrack.data.database.DatabaseDriverFactory
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidPlatformModule = module {
    single<DatabaseDriverFactory> { AndroidDatabaseDriverFactory(androidContext()) }
}
