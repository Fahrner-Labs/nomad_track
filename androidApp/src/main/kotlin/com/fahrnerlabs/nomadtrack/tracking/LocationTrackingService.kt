package com.fahrnerlabs.nomadtrack.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import co.touchlab.kermit.Logger
import com.fahrnerlabs.nomadtrack.MainActivity
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.data.geocoding.ReverseGeocoder
import com.fahrnerlabs.nomadtrack.domain.model.PingSource
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import com.fahrnerlabs.nomadtrack.domain.usecase.ProcessNewPingsUseCase
import com.fahrnerlabs.nomadtrack.domain.integrity.SealPingChainUseCase
import com.fahrnerlabs.nomadtrack.domain.usecase.ThinOldPingsUseCase
import com.fahrnerlabs.nomadtrack.notifications.NewCountryPromptCoordinator
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.android.ext.android.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class LocationTrackingService : Service() {

    private val pingRepository: LocationPingRepository by inject()
    private val reverseGeocoder: ReverseGeocoder by inject()
    private val processNewPings: ProcessNewPingsUseCase by inject()
    private val thinOldPings: ThinOldPingsUseCase by inject()
    private val sealPingChain: SealPingChainUseCase by inject()
    private val newCountryPromptCoordinator: NewCountryPromptCoordinator by inject()
    private val geofenceManager: GeofenceManager by inject()
    private val preferences: TrackingPreferences by inject()

    private val pingMutex = Mutex()

    private val log = Logger.withTag(TAG)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var fusedClient: FusedLocationProviderClient
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach(::handleLocation)
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        log.i { "service created" }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                log.i { "stop requested" }
                stopTracking()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> {
                log.i { "refresh requested (geofence wake-up)" }
                startTracking()
                requestImmediateFix()
            }
            else -> startTracking()
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startTracking() {
        if (!hasForegroundLocationPermission()) {
            // Android 14+ throws SecurityException from startForeground with the
            // location type when no location permission is held. Reaching this state
            // means the user revoked the permission while tracking was enabled —
            // disable the pref so process restarts stop retrying into a crash loop.
            log.w { "location permission missing — disabling tracking" }
            preferences.setEnabled(false)
            // Android drops OS geofences on permission revoke; clear the persisted
            // centre too, or re-enabling tracking nearby would skip re-registration.
            preferences.clearFenceCenter()
            stopSelf()
            return
        }
        runCatching {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        }.onFailure { error ->
            log.e(error) { "startForeground failed — stopping" }
            stopSelf()
            return
        }
        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            POLL_INTERVAL.inWholeMilliseconds,
        )
            .setMinUpdateIntervalMillis(MIN_POLL_INTERVAL.inWholeMilliseconds)
            .setMinUpdateDistanceMeters(MIN_DISPLACEMENT_METERS)
            .build()
        runCatching {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        }.onSuccess {
            log.i { "location updates requested (every ${POLL_INTERVAL.inWholeHours} h)" }
        }.onFailure { error ->
            log.e(error) { "requestLocationUpdates failed — stopping" }
            stopTracking()
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestImmediateFix() {
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    log.d { "geofence-triggered fresh fix" }
                    handleLocation(location)
                }
            }
            .addOnFailureListener { error ->
                log.w(error) { "getCurrentLocation failed" }
            }
    }

    private fun stopTracking() {
        fusedClient.removeLocationUpdates(locationCallback)
        // NonCancellable detaches the unregister from [scope], which onDestroy cancels
        // as soon as stopSelf() below tears the service down — a plain launch would be
        // cancelled before (or midway through) removing the OS fence.
        scope.launch(NonCancellable) { geofenceManager.unregister() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleLocation(location: Location) {
        // No raw coordinates in logs — the file is user-shareable (see FileLogWriter).
        log.d { "ping received (${location.accuracy} m accuracy)" }
        scope.launch {
            pingMutex.withLock {
                val countryCode = runCatching {
                    reverseGeocoder.resolveCountryCode(location.latitude, location.longitude)
                }.getOrElse { error ->
                    log.w(error) { "reverse geocoding failed" }
                    null
                }
                pingRepository.insert(
                    timestamp = Clock.System.now(),
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = location.accuracy.toDouble(),
                    countryCode = countryCode,
                    source = PingSource.GPS,
                    isMock = location.isFromMockProvider,
                    // Capture-time zone (§1.10): lets day attribution bucket this
                    // ping in the zone the user was actually in.
                    tz = java.util.TimeZone.getDefault().id,
                )
                runCatching { processNewPings() }
                    .onSuccess { mutations -> newCountryPromptCoordinator.handle(mutations) }
                    .onFailure { error -> log.w(error) { "stay processing failed" } }
                runCatching { geofenceManager.ensureFenceFor(location.latitude, location.longitude) }
                    .onFailure { error -> log.w(error) { "geofence anchor failed" } }
                // Integrity chain (plan 8): seal finished days BEFORE thinning
                // touches anything. Both are self-throttled.
                runCatching { sealPingChain() }
                    .onSuccess { sealed -> if (sealed > 0) log.i { "sealed $sealed chain days" } }
                    .onFailure { error -> log.w(error) { "chain sealing failed" } }
                // Retention (§3.4): self-throttled to once per 24 h, so calling
                // per fix is cheap. Tied to ping arrival on purpose — no new
                // pings means the table isn't growing either.
                runCatching { thinOldPings() }
                    .onSuccess { deleted -> if (deleted > 0) log.i { "thinned $deleted old pings" } }
                    .onFailure { error -> log.w(error) { "ping thinning failed" } }
            }
        }
    }

    private fun buildNotification(): Notification {
        val tapIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(getString(R.string.tracking_notification_text))
            .setSmallIcon(R.drawable.ic_tracking_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(tapIntent)
            .build()
    }

    override fun onDestroy() {
        fusedClient.removeLocationUpdates(locationCallback)
        scope.cancel()
        log.i { "service destroyed" }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.fahrnerlabs.nomadtrack.action.START_TRACKING"
        const val ACTION_STOP = "com.fahrnerlabs.nomadtrack.action.STOP_TRACKING"
        const val ACTION_REFRESH = "com.fahrnerlabs.nomadtrack.action.REFRESH_TRACKING"
        const val CHANNEL_ID = "tracking"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "Tracking"
        private val POLL_INTERVAL = 6.hours
        private val MIN_POLL_INTERVAL = 30.minutes
        private const val MIN_DISPLACEMENT_METERS = 50f

        /**
         * Starts the tracking service only when the user has tracking enabled AND
         * foreground location is still granted. If the permission was revoked while
         * tracking was enabled, the pref is reset so later process starts stop
         * retrying into a crash loop. Never throws — FGS start restrictions are
         * logged, not fatal. Safe from any context that is allowed to start an FGS
         * (activity launch, BOOT_COMPLETED, geofencing event).
         */
        fun startIfEligible(
            context: Context,
            preferences: TrackingPreferences,
            cause: String,
            action: String = ACTION_START,
        ) {
            val log = Logger.withTag(TAG)
            if (!preferences.isEnabled.value) return
            if (!context.hasForegroundLocationPermission()) {
                log.w { "$cause: tracking enabled but location permission missing — disabling tracking" }
                preferences.setEnabled(false)
                // See startTracking(): the OS fence died with the permission; a stale
                // persisted centre would suppress re-registration after re-enable.
                preferences.clearFenceCenter()
                return
            }
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                this.action = action
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { error -> log.e(error) { "$cause: could not start tracking service" } }
        }

        fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService<NotificationManager>() ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.tracking_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.tracking_notification_channel_description)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
