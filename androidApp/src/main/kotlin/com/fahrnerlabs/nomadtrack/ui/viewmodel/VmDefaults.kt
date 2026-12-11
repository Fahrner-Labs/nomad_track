package com.fahrnerlabs.nomadtrack.ui.viewmodel

/**
 * Default StateFlow sharing timeout for every ViewModel in the app — long
 * enough to survive configuration changes, short enough to stop upstream
 * work soon after the screen goes away. Was declared privately in 14 files
 * (review §4.8).
 */
const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
