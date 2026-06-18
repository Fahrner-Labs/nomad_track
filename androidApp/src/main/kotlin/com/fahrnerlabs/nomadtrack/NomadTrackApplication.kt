package com.fahrnerlabs.nomadtrack

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import com.fahrnerlabs.nomadtrack.backup.AutoBackupScheduler
import com.fahrnerlabs.nomadtrack.di.androidPlatformModule
import com.fahrnerlabs.nomadtrack.di.appModule
import com.fahrnerlabs.nomadtrack.di.databaseModule
import com.fahrnerlabs.nomadtrack.di.geocoderModule
import com.fahrnerlabs.nomadtrack.di.repositoryModule
import com.fahrnerlabs.nomadtrack.notifications.DocumentExpiryScannerWorker
import com.fahrnerlabs.nomadtrack.notifications.DocumentNotifications
import com.fahrnerlabs.nomadtrack.notifications.VisaExpiryScannerWorker
import com.fahrnerlabs.nomadtrack.notifications.VisaNotifications
import com.fahrnerlabs.nomadtrack.tracking.LocationTrackingService
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.ui.di.viewModelModule
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class NomadTrackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        org.maplibre.android.MapLibre.getInstance(this)
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@NomadTrackApplication)
            modules(
                databaseModule,
                androidPlatformModule,
                repositoryModule,
                viewModelModule,
                geocoderModule,
                appModule,
            )
        }
        LocationTrackingService.ensureNotificationChannel(this)
        VisaNotifications.ensureChannels(this)
        DocumentNotifications.ensureChannels(this)
        VisaExpiryScannerWorker.schedulePeriodic(this)
        DocumentExpiryScannerWorker.schedulePeriodic(this)
        get<AutoBackupScheduler>().start(
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default),
        )
        if (get<TrackingPreferences>().isEnabled.value) {
            val intent = Intent(this, LocationTrackingService::class.java).apply {
                action = LocationTrackingService.ACTION_START
            }
            ContextCompat.startForegroundService(this, intent)
        }
    }
}
