package com.fahrnerlabs.nomadtrack.data.geocoding

interface ReverseGeocoder {
    suspend fun resolveCountryCode(latitude: Double, longitude: Double): String?
}
