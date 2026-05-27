package com.fahrnerlabs.nomadtrack

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fahrnerlabs.nomadtrack.notifications.VisaReminderTriggers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val reminderTriggers: VisaReminderTriggers by inject()

    private val _deeplinkIntents = MutableSharedFlow<Intent>(replay = 1, extraBufferCapacity = 4)
    val deeplinkIntents: SharedFlow<Intent> = _deeplinkIntents.asSharedFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        intent?.let { _deeplinkIntents.tryEmit(it) }

        setContent {
            NomadTrackApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        _deeplinkIntents.tryEmit(intent)
    }

    override fun onResume() {
        super.onResume()
        reminderTriggers.onForeground()
    }
}
