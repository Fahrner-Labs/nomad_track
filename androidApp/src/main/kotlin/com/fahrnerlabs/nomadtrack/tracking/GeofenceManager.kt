package com.fahrnerlabs.nomadtrack.tracking

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import co.touchlab.kermit.Logger
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Single-fence "follow the user" geofence. Registers a [FENCE_RADIUS_METERS] (100 km)
 * circular EXIT fence around the user's current location. On each fresh location fix
 * we check whether the user has drifted more than [REANCHOR_THRESHOLD_M] from the
 * fence centre and, if so, re-register.
 *
 * The fence wakes the service via [GeofenceReceiver] when the user crosses ~100 km
 * from where the fence was anchored — which catches almost every cross-border move
 * the 6 h polling cadence would otherwise be slow to notice.
 */
class GeofenceManager(
    context: Context,
    private val preferences: TrackingPreferences,
) {
    private val applicationContext = context.applicationContext
    private val client: GeofencingClient = LocationServices.getGeofencingClient(applicationContext)
    private val log = Logger.withTag(TAG)

    private val pendingIntent: PendingIntent by lazy {
        val intent = Intent(applicationContext, GeofenceReceiver::class.java)
        PendingIntent.getBroadcast(
            applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
    }

    suspend fun ensureFenceFor(lat: Double, lng: Double) {
        val existing = preferences.fenceCenter.value
        if (existing != null) {
            val drift = haversineMeters(existing.lat, existing.lng, lat, lng)
            if (drift < REANCHOR_THRESHOLD_M) return
            log.i { "Re-anchoring geofence — drifted ${drift.toInt()} m" }
        }
        register(lat, lng)
    }

    suspend fun unregister() {
        // Clear the persisted centre first: if the process dies before removeGeofences
        // completes, a cleared pref self-heals (next enable re-registers over the same
        // FENCE_ID), whereas a stale pref would suppress re-registration and leave the
        // app blind to border crossings. OS removal is best-effort — orphaned fences
        // fire into GeofenceReceiver, which drops them while tracking is disabled.
        preferences.clearFenceCenter()
        runCatching { client.removeGeofences(listOf(FENCE_ID)).await() }
            .onFailure { log.w(it) { "removeGeofences failed" } }
    }

    @SuppressLint("MissingPermission")
    private suspend fun register(lat: Double, lng: Double) {
        val geofence = Geofence.Builder()
            .setRequestId(FENCE_ID)
            .setCircularRegion(lat, lng, FENCE_RADIUS_METERS)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()
        runCatching { client.addGeofences(request, pendingIntent).await() }
            .onSuccess {
                preferences.setFenceCenter(lat, lng)
                log.i { "Geofence registered at $lat,$lng (${FENCE_RADIUS_METERS.toInt()} m)" }
            }
            .onFailure { log.w(it) { "addGeofences failed" } }
    }

    companion object {
        const val FENCE_ID = "nomadtrack_residence_fence"
        const val FENCE_RADIUS_METERS = 100_000f
        const val REANCHOR_THRESHOLD_M = 50_000.0
        private const val REQUEST_CODE = 1001
        private const val TAG = "GeofenceManager"
    }
}

internal fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6_371_000.0
    val dLat = (lat2 - lat1).toRadians()
    val dLng = (lng2 - lng1).toRadians()
    val a = sin(dLat / 2).pow(2) +
        cos(lat1.toRadians()) * cos(lat2.toRadians()) * sin(dLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

private fun Double.toRadians(): Double = this * PI / 180.0
