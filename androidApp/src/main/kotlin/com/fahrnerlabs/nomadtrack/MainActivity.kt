package com.fahrnerlabs.nomadtrack

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.fahrnerlabs.nomadtrack.applock.AppLockAuthenticator
import com.fahrnerlabs.nomadtrack.applock.AppLockManager
import com.fahrnerlabs.nomadtrack.applock.AppLockPreferences
import com.fahrnerlabs.nomadtrack.applock.LockScreen
import com.fahrnerlabs.nomadtrack.notifications.DocumentReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.LimitReminderTriggers
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import com.fahrnerlabs.nomadtrack.share.IncomingShare
import com.fahrnerlabs.nomadtrack.share.ShareIntakeHolder
import com.fahrnerlabs.nomadtrack.tracking.LocationTrackingService
import com.fahrnerlabs.nomadtrack.tracking.TrackingPreferences
import com.fahrnerlabs.nomadtrack.ui.theme.NomadTrackTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import androidx.compose.ui.res.stringResource
import org.koin.android.ext.android.inject

// FragmentActivity (not ComponentActivity) because BiometricPrompt hosts its
// UI in a fragment; everything else is unaffected — it's a subclass.
class MainActivity : FragmentActivity() {

    private val reminderTriggers: VisaReminderTriggers by inject()
    private val documentReminderTriggers: DocumentReminderTriggers by inject()
    private val tripVisaReminderTriggers: com.fahrnerlabs.nomadtrack.notifications.TripVisaReminderTriggers by inject()
    private val limitReminderTriggers: LimitReminderTriggers by inject()
    private val shareIntake: ShareIntakeHolder by inject()
    private val trackingPreferences: TrackingPreferences by inject()
    private val appLockManager: AppLockManager by inject()
    private val appLockPreferences: AppLockPreferences by inject()

    private val _deeplinkIntents = MutableSharedFlow<Intent>(replay = 1, extraBufferCapacity = 4)
    val deeplinkIntents: SharedFlow<Intent> = _deeplinkIntents.asSharedFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Re-arm tracking on app launch (an activity start may legally start an FGS;
        // Application.onCreate may not — it also runs for background process starts).
        // Also resync the boot receiver component in case the pref was written by a
        // build before the component was gated on tracking.
        trackingPreferences.syncBootReceiver()
        LocationTrackingService.startIfEligible(this, trackingPreferences, cause = "app launch")

        // Only on a fresh launch: after a configuration change getIntent() still returns
        // the original share/deeplink intent, and re-routing it would re-stage the share
        // and yank the user back into the attach flow on every rotation.
        if (savedInstanceState == null) {
            intent?.let(::routeIncomingIntent)
        }

        setContent {
            val locked by appLockManager.locked.collectAsState()
            val lockEnabled by appLockPreferences.enabled.collectAsState()
            // Blank the recents/app-switcher preview while the lock is on —
            // unlike FLAG_SECURE this doesn't block ordinary screenshots.
            LaunchedEffect(lockEnabled) { setRecentsScreenshotEnabled(!lockEnabled) }
            if (locked) {
                NomadTrackTheme {
                    val promptTitle = stringResource(R.string.lock_prompt_title)
                    val requestUnlock = {
                        appLockManager.noteAuthStarted()
                        AppLockAuthenticator.authenticate(this, promptTitle) { ok ->
                            if (ok) appLockManager.unlock() else appLockManager.noteAuthFinished()
                        }
                    }
                    LockScreen(onUnlockClick = requestUnlock)
                    LaunchedEffect(Unit) { requestUnlock() }
                }
            } else {
                NomadTrackApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        reminderTriggers.onForeground()
        documentReminderTriggers.onForeground()
        tripVisaReminderTriggers.onForeground()
        limitReminderTriggers.onForeground()
    }

    /**
     * Dispatches an incoming intent to either the share flow or the existing
     * deep-link flow. Share intents (ACTION_SEND with a stream URI) are
     * captured by [shareIntake] and re-emitted as a synthetic deep link so
     * NomadTrackApp's collector can route to the ShareReceiver screen with
     * the same machinery used by visa reminders.
     */
    private fun routeIncomingIntent(intent: Intent) {
        val share = extractShareIfAny(intent)
        if (share != null) {
            shareIntake.stage(share)
            _deeplinkIntents.tryEmit(
                Intent(Intent.ACTION_VIEW, Uri.parse(SHARE_DEEPLINK)),
            )
        } else {
            _deeplinkIntents.tryEmit(intent)
        }
    }

    private fun extractShareIfAny(intent: Intent): IncomingShare? {
        if (intent.action != Intent.ACTION_SEND) return null
        val uri = intent.streamUri() ?: return null
        val mime = intent.type ?: return null
        return IncomingShare(uri = uri, mimeType = mime)
    }

    @Suppress("DEPRECATION")
    private fun Intent.streamUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
    }

    private companion object {
        const val SHARE_DEEPLINK = "nomadtrack://share-receiver"
    }
}
