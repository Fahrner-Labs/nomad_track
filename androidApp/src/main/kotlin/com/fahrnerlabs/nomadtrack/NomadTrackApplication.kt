package com.fahrnerlabs.nomadtrack

import android.app.Application
import com.fahrnerlabs.nomadtrack.di.androidPlatformModule
import com.fahrnerlabs.nomadtrack.di.databaseModule
import com.fahrnerlabs.nomadtrack.di.repositoryModule
import com.fahrnerlabs.nomadtrack.ui.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class NomadTrackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@NomadTrackApplication)
            modules(
                databaseModule,
                androidPlatformModule,
                repositoryModule,
                viewModelModule,
            )
        }
    }
}
