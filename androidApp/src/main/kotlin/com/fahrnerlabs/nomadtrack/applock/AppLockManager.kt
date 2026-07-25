package com.fahrnerlabs.nomadtrack.applock

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import com.fahrnerlabs.nomadtrack.domain.applock.AppLockTimeout
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the process-wide locked/unlocked state and re-locks based on the
 * process lifecycle (NOT the activity lifecycle — configuration changes
 * must not lock the app).
 *
 * Cold start: locked whenever the lock is enabled. Backgrounding: ON_STOP
 * stamps the wall-away time; ON_START asks [AppLockTimeout.shouldRelock].
 */
class AppLockManager(
    private val preferences: AppLockPreferences,
) : DefaultLifecycleObserver {

    private val _locked = MutableStateFlow(preferences.enabled.value)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    /**
     * The device-credential fallback opens a system activity, which stops us
     * mid-authentication; without this guard an IMMEDIATE lock would re-lock
     * during its own unlock (or during the settings-toggle confirmation).
     */
    @Volatile
    private var authInProgress = false

    private var backgroundedAtMs: Long? = null

    /** Call once from Application.onCreate (main thread). */
    fun attach() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!preferences.enabled.value || authInProgress) return
        backgroundedAtMs = SystemClock.elapsedRealtime()
        // Lock eagerly so no unlocked frame can flash on return.
        if (preferences.timeout.value == AppLockTimeout.IMMEDIATE) {
            _locked.value = true
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (!preferences.enabled.value) return
        val away = backgroundedAtMs ?: return
        backgroundedAtMs = null
        if (preferences.timeout.value.shouldRelock(SystemClock.elapsedRealtime() - away)) {
            _locked.value = true
        }
    }

    fun noteAuthStarted() {
        authInProgress = true
    }

    fun noteAuthFinished() {
        authInProgress = false
    }

    fun unlock() {
        authInProgress = false
        _locked.value = false
    }
}
