package com.fahrnerlabs.nomadtrack.tracking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Foreground-location permission check shared by every code path that starts
 * [LocationTrackingService]. Coarse alone is sufficient: country-level tracking does
 * not need fine accuracy, and on Android 14+ either permission satisfies the
 * requirement for startForeground with FOREGROUND_SERVICE_TYPE_LOCATION.
 */
fun Context.hasForegroundLocationPermission(): Boolean =
    hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
