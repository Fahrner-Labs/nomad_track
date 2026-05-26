package com.fahrnerlabs.nomadtrack.data.geocoding

interface CountryBoundaryLoader {
    suspend fun load(): List<CountryPolygon>
}
