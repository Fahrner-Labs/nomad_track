package com.fahrnerlabs.nomadtrack.di

import com.fahrnerlabs.nomadtrack.data.database.AndroidDatabaseDriverFactory
import com.fahrnerlabs.nomadtrack.data.integrity.MessageDigestHasher
import com.fahrnerlabs.nomadtrack.data.database.DatabaseDriverFactory
import com.fahrnerlabs.nomadtrack.domain.integrity.Hasher
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidPlatformModule = module {
    single<DatabaseDriverFactory> { AndroidDatabaseDriverFactory(androidContext()) }
    single<Hasher> { MessageDigestHasher() }
}
