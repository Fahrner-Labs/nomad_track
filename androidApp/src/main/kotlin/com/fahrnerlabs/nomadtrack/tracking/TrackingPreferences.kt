package com.fahrnerlabs.nomadtrack.tracking

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TrackingPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isEnabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _fenceCenter = MutableStateFlow(readFenceCenter())
    val fenceCenter: StateFlow<FenceCenter?> = _fenceCenter.asStateFlow()

    fun setEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        BootCompletedReceiver.setEnabled(appContext, value)
        _isEnabled.value = value
    }

    /** Syncs the boot receiver component with the persisted pref at app launch. */
    fun syncBootReceiver() {
        BootCompletedReceiver.setEnabled(appContext, _isEnabled.value)
    }

    fun setFenceCenter(lat: Double, lng: Double) {
        prefs.edit()
            .putString(KEY_FENCE_LAT, lat.toString())
            .putString(KEY_FENCE_LNG, lng.toString())
            .apply()
        _fenceCenter.value = FenceCenter(lat, lng)
    }

    fun clearFenceCenter() {
        prefs.edit().remove(KEY_FENCE_LAT).remove(KEY_FENCE_LNG).apply()
        _fenceCenter.value = null
    }

    private fun readFenceCenter(): FenceCenter? {
        val lat = prefs.getString(KEY_FENCE_LAT, null)?.toDoubleOrNull() ?: return null
        val lng = prefs.getString(KEY_FENCE_LNG, null)?.toDoubleOrNull() ?: return null
        return FenceCenter(lat, lng)
    }

    private companion object {
        const val PREFS_NAME = "nomadtrack_tracking"
        const val KEY_ENABLED = "tracking_enabled"
        const val KEY_FENCE_LAT = "fence_lat"
        const val KEY_FENCE_LNG = "fence_lng"
    }
}

data class FenceCenter(val lat: Double, val lng: Double)
