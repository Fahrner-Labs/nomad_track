package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import kotlin.time.Instant

/**
 * Snapshot of a country the user is currently being seen in, but where the detector
 * has not yet committed to opening a stay (thresholds in [StayDetectionConfig] unmet).
 * Pure UI signal — never persisted.
 */
data class PendingStay(
    val countryCode: String,
    val pingCount: Int,
    val firstPingAt: Instant,
    val lastPingAt: Instant,
)

/**
 * Looks at the tail of [recentPings] (the latest contiguous run of same-country pings),
 * and returns it as a [PendingStay] when:
 *   - the run's country differs from [openStay]'s country (or there's no open stay), AND
 *   - the run does not yet qualify for stay detection.
 *
 * Returns null when the user is still inside the open stay's country, when a fresh ping
 * has not arrived from a new country yet, or when the run already qualifies — in the
 * last case the detector will open the stay on its next pass, so no pending banner is
 * needed.
 */
fun computePendingStay(
    recentPings: List<LocationPing>,
    openStay: CountryStay?,
    config: StayDetectionConfig = StayDetectionConfig(),
): PendingStay? {
    val geocoded = recentPings
        .filter { it.countryCode != null }
        .sortedBy { it.timestamp }
    val latestCountry = geocoded.lastOrNull()?.countryCode ?: return null
    if (latestCountry == openStay?.countryCode) return null

    val tail = geocoded.asReversed()
        .takeWhile { it.countryCode == latestCountry }
        .reversed()

    val span = tail.last().timestamp - tail.first().timestamp
    if (tail.size >= config.minPingsForStay && span >= config.minStayDuration) return null

    return PendingStay(
        countryCode = latestCountry,
        pingCount = tail.size,
        firstPingAt = tail.first().timestamp,
        lastPingAt = tail.last().timestamp,
    )
}
