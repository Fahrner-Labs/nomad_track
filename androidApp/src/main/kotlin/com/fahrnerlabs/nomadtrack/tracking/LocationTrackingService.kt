package com.fahrnerlabs.nomadtrack.tracking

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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

class LocationTrackingService : Service() {

    private val pingRepository: LocationPingRepository by inject()
    private val reverseGeocoder: ReverseGeocoder by inject()
    private val processNewPings: ProcessNewPingsUseCase by inject()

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
            else -> startTracking()
        }
        return START_STICKY
    }

    private fun startTracking() {
        startForeground(
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            INTERVAL.inWholeMilliseconds,
        )
            .setMinUpdateIntervalMillis(MIN_INTERVAL.inWholeMilliseconds)
            .setMinUpdateDistanceMeters(MIN_DISPLACEMENT_METERS)
            .build()
        try {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            log.i { "location updates requested (every ${INTERVAL.inWholeMinutes} min)" }
        } catch (e: SecurityException) {
            log.e(e) { "location permission missing — stopping" }
            stopTracking()
        }
    }

    private fun stopTracking() {
        fusedClient.removeLocationUpdates(locationCallback)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleLocation(location: Location) {
        log.d { "ping ${location.latitude},${location.longitude} (${location.accuracy} m)" }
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
                )
                runCatching { processNewPings() }
                    .onFailure { error -> log.w(error) { "stay processing failed" } }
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
        const val CHANNEL_ID = "tracking"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "Tracking"
        private val INTERVAL = 30.minutes
        private val MIN_INTERVAL = 15.minutes
        private const val MIN_DISPLACEMENT_METERS = 50f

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
