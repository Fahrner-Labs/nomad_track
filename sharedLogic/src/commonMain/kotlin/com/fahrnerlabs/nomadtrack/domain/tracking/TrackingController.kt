package com.fahrnerlabs.nomadtrack.domain.tracking

import kotlinx.coroutines.flow.StateFlow

interface TrackingController {
    val isTracking: StateFlow<Boolean>
    fun start()
    fun stop()
}
