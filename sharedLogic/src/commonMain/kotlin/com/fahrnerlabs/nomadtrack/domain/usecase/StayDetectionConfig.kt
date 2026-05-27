package com.fahrnerlabs.nomadtrack.domain.usecase

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

data class StayDetectionConfig(
    val minPingsForStay: Int = DEFAULT_MIN_PINGS,
    val minStayDuration: Duration = DEFAULT_MIN_DURATION,
    val highConfidenceMinPings: Int = DEFAULT_HIGH_CONFIDENCE_MIN_PINGS,
    val mediumConfidenceMinPings: Int = DEFAULT_MEDIUM_CONFIDENCE_MIN_PINGS,
) {
    companion object {
        const val DEFAULT_MIN_PINGS = 2
        const val DEFAULT_HIGH_CONFIDENCE_MIN_PINGS = 10
        const val DEFAULT_MEDIUM_CONFIDENCE_MIN_PINGS = 5
        val DEFAULT_MIN_DURATION: Duration = 4.hours
    }
}
