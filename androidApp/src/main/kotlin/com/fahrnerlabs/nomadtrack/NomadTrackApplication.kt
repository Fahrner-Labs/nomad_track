package com.fahrnerlabs.nomadtrack

import android.app.Application
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.fahrnerlabs.nomadtrack.backup.AutoBackupScheduler
import com.fahrnerlabs.nomadtrack.di.androidPlatformModule
import com.fahrnerlabs.nomadtrack.di.appModule
import com.fahrnerlabs.nomadtrack.di.databaseModule
import com.fahrnerlabs.nomadtrack.di.geocoderModule
import com.fahrnerlabs.nomadtrack.di.repositoryModule
import com.fahrnerlabs.nomadtrack.domain.preferences.UserPreferences
import kotlinx.coroutines.launch
import com.fahrnerlabs.nomadtrack.notifications.DocumentExpiryScannerWorker
import com.fahrnerlabs.nomadtrack.notifications.DocumentNotifications
import com.fahrnerlabs.nomadtrack.notifications.LimitNotifications
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderScannerWorker
import com.fahrnerlabs.nomadtrack.notifications.VisaExpiryScannerWorker
import com.fahrnerlabs.nomadtrack.notifications.VisaNotifications
import com.fahrnerlabs.nomadtrack.tracking.LocationTrackingService
import com.fahrnerlabs.nomadtrack.ui.di.viewModelModule
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.koin.core.module.Module

open class NomadTrackApplication : Application() {
    protected open fun extraModules(): List<Module> = emptyList()

    protected open fun allowKoinOverrides(): Boolean = false

    override fun onCreate() {
        super.onCreate()
        // Keep verbose/debug/info logs — which can carry coordinates and other
        // sensitive data — out of release logcat. Only warnings and above ship.
        Logger.setMinSeverity(if (BuildConfig.DEBUG) Severity.Verbose else Severity.Warn)
        org.maplibre.android.MapLibre.getInstance(this)
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.ERROR)
            androidContext(this@NomadTrackApplication)
            allowOverride(allowKoinOverrides())
            modules(
                databaseModule,
                androidPlatformModule,
                repositoryModule,
                viewModelModule,
                geocoderModule,
                appModule,
            )
            modules(extraModules())
        }
        // Mirror logs to a capped on-device file for user-exported diagnostics
        // (alongside the default logcat writer). Registered right after Koin so
        // it captures everything from here on.
        val fileLogWriter = get<com.fahrnerlabs.nomadtrack.logging.FileLogWriter>()
        Logger.addLogWriter(fileLogWriter)
        // Capture uncaught crashes into that same file so they appear in the
        // user-shared diagnostics — uncaught exceptions never flow through
        // Kermit. Chain to the previous handler so the OS crash dialog and
        // Play's Android-vitals crash reporting still fire.
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            fileLogWriter.logCrashBlocking(thread, throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
        // Apply the persisted log level and keep it live — the "Detailed
        // logging" toggle in Settings flips Kermit's min severity at runtime.
        val userPreferences = get<UserPreferences>()
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default,
        ).launch {
            userPreferences.verboseLogging.collect { verbose ->
                Logger.setMinSeverity(
                    if (verbose || BuildConfig.DEBUG) Severity.Verbose else Severity.Warn,
                )
            }
        }
        // Process-lifecycle re-lock watcher; must be registered on the main
        // thread, which Application.onCreate guarantees.
        get<com.fahrnerlabs.nomadtrack.applock.AppLockManager>().attach()
        LocationTrackingService.ensureNotificationChannel(this)
        VisaNotifications.ensureChannels(this)
        DocumentNotifications.ensureChannels(this)
        LimitNotifications.ensureChannels(this)
        VisaExpiryScannerWorker.schedulePeriodic(this)
        DocumentExpiryScannerWorker.schedulePeriodic(this)
        LimitReminderScannerWorker.schedulePeriodic(this)
        com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderScannerWorker.schedulePeriodic(this)
        get<AutoBackupScheduler>().start(
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default),
        )
        // Deliberately NO tracking-service start here: Application.onCreate also runs
        // when WorkManager wakes the process in the background, where FGS starts throw
        // ForegroundServiceStartNotAllowedException. MainActivity (app launch) and
        // BootCompletedReceiver (reboot) cover the re-arm cases.
    }
}
