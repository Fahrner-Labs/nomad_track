package com.fahrnerlabs.nomadtrack.data.seed

import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence
import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class SampleDataSeeder(
    private val stayRepository: CountryStayRepository,
    private val enabled: Boolean = false,
    private val clock: Clock = Clock.System,
    private val seedGate: () -> Boolean = { true },
) {
    suspend fun seedIfEmpty() {
        if (!enabled || !seedGate()) return
        if (stayRepository.count() > 0L) return
        val now = clock.now()
        stayRepository.insertClosedStay(
            countryCode = "MA",
            entryAt = now - 87.days,
            exitAt = now - 72.days,
            entryLat = 33.5731,
            entryLng = -7.5898,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.MEDIUM,
        )
        stayRepository.insertClosedStay(
            countryCode = "PT",
            entryAt = now - 72.days,
            exitAt = now - 51.days,
            entryLat = 38.7223,
            entryLng = -9.1393,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        stayRepository.insertClosedStay(
            countryCode = "ES",
            entryAt = now - 51.days,
            exitAt = now - 36.days,
            entryLat = 40.4168,
            entryLng = -3.7038,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        stayRepository.insertClosedStay(
            countryCode = "IT",
            entryAt = now - 36.days,
            exitAt = now - 24.days,
            entryLat = 41.9028,
            entryLng = 12.4964,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        stayRepository.insertClosedStay(
            countryCode = "FR",
            entryAt = now - 24.days,
            exitAt = now - 12.days,
            entryLat = 48.8566,
            entryLng = 2.3522,
            exitLat = null,
            exitLng = null,
            confidence = StayConfidence.HIGH,
        )
        stayRepository.insertOpenStay(
            countryCode = "DE",
            entryAt = now - 12.days,
            entryLat = 52.520008,
            entryLng = 13.404954,
            confidence = StayConfidence.HIGH,
        )
    }
}
