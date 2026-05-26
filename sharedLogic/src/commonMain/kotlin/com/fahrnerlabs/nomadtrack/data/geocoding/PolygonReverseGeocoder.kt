package com.fahrnerlabs.nomadtrack.data.geocoding

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PolygonReverseGeocoder(
    private val loader: CountryBoundaryLoader,
) : ReverseGeocoder {

    private val mutex = Mutex()
    private var cached: List<CountryPolygon>? = null

    override suspend fun resolveCountryCode(latitude: Double, longitude: Double): String? {
        val polys = ensureLoaded()
        for (poly in polys) {
            if (poly.contains(latitude, longitude)) return poly.isoCode
        }
        return null
    }

    private suspend fun ensureLoaded(): List<CountryPolygon> {
        cached?.let { return it }
        return mutex.withLock {
            cached ?: loader.load().also { cached = it }
        }
    }
}
