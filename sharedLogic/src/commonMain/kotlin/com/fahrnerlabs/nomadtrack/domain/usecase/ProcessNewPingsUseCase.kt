package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.repository.CountryStayRepository
import com.fahrnerlabs.nomadtrack.domain.repository.LocationPingRepository
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/**
 * Runs [detectStays] over recently captured pings and applies the resulting mutations
 * to the country_stays table. Idempotent: re-running with no new pings (or pings that
 * stay inside the open stay's country) yields no mutations.
 *
 * Lookback window starts at the current open stay's entry timestamp (those pings are
 * already represented by the open stay) — if there is no open stay, falls back to
 * [DEFAULT_LOOKBACK] days so first-run still catches recent history.
 */
class ProcessNewPingsUseCase(
    private val stayRepository: CountryStayRepository,
    private val pingRepository: LocationPingRepository,
    private val config: StayDetectionConfig = StayDetectionConfig(),
    private val clock: Clock = Clock.System,
    private val fallbackLookback: Duration = DEFAULT_LOOKBACK,
) {
    suspend operator fun invoke(): List<StayMutation> {
        val openStay = stayRepository.getCurrentAuto()
        val from = openStay?.entryAt ?: (clock.now() - fallbackLookback)
        val pings = pingRepository.getSince(from)
        val mutations = detectStays(pings, openStay, config)
        for (mutation in mutations) apply(mutation)
        return mutations
    }

    private suspend fun apply(mutation: StayMutation) {
        when (mutation) {
            is StayMutation.CloseStay -> stayRepository.closeStay(
                id = mutation.stayId,
                exitAt = mutation.exitAt,
                exitLat = mutation.exitLat,
                exitLng = mutation.exitLng,
            )
            is StayMutation.OpenStay -> stayRepository.insertOpenStay(
                countryCode = mutation.countryCode,
                entryAt = mutation.entryAt,
                entryLat = mutation.entryLat,
                entryLng = mutation.entryLng,
                confidence = mutation.confidence,
            )
            is StayMutation.InsertClosedStay -> stayRepository.insertClosedStay(
                countryCode = mutation.countryCode,
                entryAt = mutation.entryAt,
                exitAt = mutation.exitAt,
                entryLat = mutation.entryLat,
                entryLng = mutation.entryLng,
                exitLat = mutation.exitLat,
                exitLng = mutation.exitLng,
                confidence = mutation.confidence,
            )
        }
    }

    private companion object {
        val DEFAULT_LOOKBACK: Duration = 30.days
    }
}
