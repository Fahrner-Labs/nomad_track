package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.database.DatabaseDriverFactory
import com.fahrnerlabs.nomadtrack.data.database.IosDatabaseDriverFactory
import org.koin.dsl.module

val iosPlatformModule = module {
    single<DatabaseDriverFactory> { IosDatabaseDriverFactory() }
}
