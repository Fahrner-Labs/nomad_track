package com.fahrnerlabs.nomadtrack.domain.usecase

import com.fahrnerlabs.nomadtrack.domain.model.CountryStay
import com.fahrnerlabs.nomadtrack.domain.model.LocationPing
import com.fahrnerlabs.nomadtrack.domain.model.StayConfidence

/**
 * Pure stay-detection algorithm.
 *
 * Walks geocoded pings in time order, groups consecutive same-country pings into runs,
 * filters out runs that don't meet [StayDetectionConfig.minPingsForStay] and
 * [StayDetectionConfig.minStayDuration], and emits the mutations needed to bring the
 * country_stays table in line with the run boundaries.
 *
 * Adjacent stays touch — when run A is followed by qualifying run B, A's exit timestamp
 * equals B's first ping. Non-qualifying runs between qualifying ones are noise and ignored.
 */
fun detectStays(
    pings: List<LocationPing>,
    openStay: CountryStay?,
    config: StayDetectionConfig = StayDetectionConfig(),
): List<StayMutation> {
    val geocoded = pings
        .filter { it.countryCode != null }
        .sortedBy { it.timestamp }
    if (geocoded.isEmpty()) return emptyList()

    val qualifying = groupRuns(geocoded).filter { it.qualifies(config) }
    if (qualifying.isEmpty()) return emptyList()

    val mutations = mutableListOf<StayMutation>()
    var currentOpenCountry = openStay?.countryCode
    var currentOpenId = openStay?.id

    qualifying.forEachIndexed { idx, run ->
        if (run.countryCode == currentOpenCountry) return@forEachIndexed

        currentOpenId?.let { id ->
            mutations += StayMutation.CloseStay(
                stayId = id,
                exitAt = run.firstPing.timestamp,
                exitLat = run.firstPing.latitude,
                exitLng = run.firstPing.longitude,
            )
        }

        val nextRun = qualifying.getOrNull(idx + 1)
        if (nextRun == null) {
            mutations += StayMutation.OpenStay(
                countryCode = run.countryCode,
                entryAt = run.firstPing.timestamp,
                entryLat = run.firstPing.latitude,
                entryLng = run.firstPing.longitude,
                confidence = computeConfidence(run, config),
            )
            currentOpenCountry = run.countryCode
            currentOpenId = null
        } else {
            mutations += StayMutation.InsertClosedStay(
                countryCode = run.countryCode,
                entryAt = run.firstPing.timestamp,
                exitAt = nextRun.firstPing.timestamp,
                entryLat = run.firstPing.latitude,
                entryLng = run.firstPing.longitude,
                exitLat = nextRun.firstPing.latitude,
                exitLng = nextRun.firstPing.longitude,
                confidence = computeConfidence(run, config),
            )
            currentOpenCountry = null
            currentOpenId = null
        }
    }

    return mutations
}

private data class PingRun(
    val countryCode: String,
    val pings: List<LocationPing>,
) {
    val firstPing: LocationPing get() = pings.first()
    val lastPing: LocationPing get() = pings.last()
    val pingCount: Int get() = pings.size

    fun qualifies(config: StayDetectionConfig): Boolean =
        pingCount >= config.minPingsForStay &&
            lastPing.timestamp - firstPing.timestamp >= config.minStayDuration
}

private fun groupRuns(pings: List<LocationPing>): List<PingRun> {
    val runs = mutableListOf<PingRun>()
    var currentCountry: String? = null
    var bucket = mutableListOf<LocationPing>()

    for (ping in pings) {
        val country = ping.countryCode ?: continue
        if (country != currentCountry) {
            if (currentCountry != null && bucket.isNotEmpty()) {
                runs += PingRun(currentCountry, bucket.toList())
            }
            currentCountry = country
            bucket = mutableListOf()
        }
        bucket += ping
    }
    if (currentCountry != null && bucket.isNotEmpty()) {
        runs += PingRun(currentCountry, bucket.toList())
    }
    return runs
}

private fun computeConfidence(run: PingRun, config: StayDetectionConfig): StayConfidence = when {
    run.pingCount >= config.highConfidenceMinPings -> StayConfidence.HIGH
    run.pingCount >= config.mediumConfidenceMinPings -> StayConfidence.MEDIUM
    else -> StayConfidence.LOW
}
