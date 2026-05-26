package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import kotlin.time.Instant

sealed interface StayMutation {
    data class CloseStay(
        val stayId: Long,
        val exitAt: Instant,
        val exitLat: Double?,
        val exitLng: Double?,
    ) : StayMutation

    data class OpenStay(
        val countryCode: String,
        val entryAt: Instant,
        val entryLat: Double?,
        val entryLng: Double?,
        val confidence: StayConfidence,
    ) : StayMutation

    data class InsertClosedStay(
        val countryCode: String,
        val entryAt: Instant,
        val exitAt: Instant,
        val entryLat: Double?,
        val entryLng: Double?,
        val exitLat: Double?,
        val exitLng: Double?,
        val confidence: StayConfidence,
    ) : StayMutation
}
