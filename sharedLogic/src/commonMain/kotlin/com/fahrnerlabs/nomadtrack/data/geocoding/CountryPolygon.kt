package com.fahrnerlabs.nomadtrack.data.geocoding

/**
 * One country's boundary geometry. A polygon or multi-polygon, each part holding one outer
 * ring plus zero or more interior rings (holes). Rings are flat DoubleArrays of (lng, lat)
 * pairs — the format we need to feed ray-casting without per-point allocations.
 */
data class CountryPolygon(
    val isoCode: String,
    val parts: List<Part>,
    val bbox: Bbox,
) {
    data class Part(val rings: List<DoubleArray>)

    data class Bbox(
        val minLat: Double,
        val minLng: Double,
        val maxLat: Double,
        val maxLng: Double,
    ) {
        fun contains(lat: Double, lng: Double): Boolean =
            lat in minLat..maxLat && lng in minLng..maxLng
    }

    fun contains(latitude: Double, longitude: Double): Boolean {
        if (!bbox.contains(latitude, longitude)) return false
        return parts.any { part -> pointInRings(longitude, latitude, part.rings) }
    }
}

private fun pointInRings(lng: Double, lat: Double, rings: List<DoubleArray>): Boolean {
    if (rings.isEmpty()) return false
    if (!pointInRing(lng, lat, rings[0])) return false
    for (i in 1 until rings.size) {
        if (pointInRing(lng, lat, rings[i])) return false
    }
    return true
}

private fun pointInRing(lng: Double, lat: Double, ring: DoubleArray): Boolean {
    val n = ring.size / 2
    if (n < MIN_RING_VERTICES) return false
    var inside = false
    var j = n - 1
    for (i in 0 until n) {
        val xi = ring[2 * i]
        val yi = ring[2 * i + 1]
        val xj = ring[2 * j]
        val yj = ring[2 * j + 1]
        val crosses = (yi > lat) != (yj > lat) &&
            lng < (xj - xi) * (lat - yi) / (yj - yi) + xi
        if (crosses) inside = !inside
        j = i
    }
    return inside
}

private const val MIN_RING_VERTICES = 3
