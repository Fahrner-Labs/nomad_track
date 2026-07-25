package com.fahrnerlabs.nomadtrack.applock

import android.content.Context
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-lock settings live in their own prefs file, not in [com.fahrnerlabs.nomadtrack.preferences.AndroidUserPreferences]:
 * the lock is a device-bound platform feature (this device's biometrics), so it
 * must never travel with backups the way user preferences do.
 */
class AppLockPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _timeout = MutableStateFlow(
        AppLockTimeout.fromStorageName(prefs.getString(KEY_TIMEOUT, null)),
    )
    val timeout: StateFlow<AppLockTimeout> = _timeout.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _enabled.value = enabled
    }

    fun setTimeout(timeout: AppLockTimeout) {
        prefs.edit().putString(KEY_TIMEOUT, timeout.name).apply()
        _timeout.value = timeout
    }

    private companion object {
        const val PREFS_NAME = "nomadtrack_applock"
        const val KEY_ENABLED = "app_lock_enabled"
        const val KEY_TIMEOUT = "app_lock_timeout"
    }
}
