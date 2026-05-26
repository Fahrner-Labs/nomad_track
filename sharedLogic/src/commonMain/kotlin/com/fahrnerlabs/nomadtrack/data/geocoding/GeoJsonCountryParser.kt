package com.fahrnerlabs.nomadtrack.data.geocoding

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private val json = Json { ignoreUnknownKeys = true }
private const val MISSING_ISO_CODE = "-99"
private val ISO_FIELDS = listOf("ISO_A2", "ISO_A2_EH")

fun parseCountryGeoJson(text: String): List<CountryPolygon> {
    val root = json.parseToJsonElement(text).jsonObject
    val features = root["features"]?.jsonArray ?: return emptyList()
    return features.mapNotNull { parseFeature(it.jsonObject) }
}

private fun parseFeature(feature: JsonObject): CountryPolygon? {
    val isoCode = readIsoCode(feature["properties"]?.jsonObject) ?: return null
    val geometry = feature["geometry"]?.jsonObject ?: return null
    val type = geometry["type"]?.jsonPrimitive?.contentOrNull ?: return null
    val coords = geometry["coordinates"]?.jsonArray ?: return null
    val parts = when (type) {
        "Polygon" -> listOf(parsePolygonCoords(coords))
        "MultiPolygon" -> coords.map { parsePolygonCoords(it.jsonArray) }
        else -> return null
    }
    if (parts.isEmpty() || parts.all { it.rings.isEmpty() }) return null
    return CountryPolygon(isoCode = isoCode, parts = parts, bbox = computeBbox(parts))
}

private fun readIsoCode(props: JsonObject?): String? {
    if (props == null) return null
    for (key in ISO_FIELDS) {
        val v = props[key]?.jsonPrimitive?.contentOrNull
        if (!v.isNullOrBlank() && v != MISSING_ISO_CODE) return v.uppercase()
    }
    return null
}

private fun parsePolygonCoords(rings: JsonArray): CountryPolygon.Part =
    CountryPolygon.Part(rings.map { parseRing(it.jsonArray) })

private fun parseRing(coords: JsonArray): DoubleArray {
    val arr = DoubleArray(coords.size * 2)
    coords.forEachIndexed { i, point ->
        val pair = point.jsonArray
        arr[2 * i] = pair[0].jsonPrimitive.double
        arr[2 * i + 1] = pair[1].jsonPrimitive.double
    }
    return arr
}

private fun computeBbox(parts: List<CountryPolygon.Part>): CountryPolygon.Bbox {
    var minLat = Double.POSITIVE_INFINITY
    var maxLat = Double.NEGATIVE_INFINITY
    var minLng = Double.POSITIVE_INFINITY
    var maxLng = Double.NEGATIVE_INFINITY
    for (part in parts) {
        for (ring in part.rings) {
            var i = 0
            while (i < ring.size) {
                val lng = ring[i]
                val lat = ring[i + 1]
                if (lat < minLat) minLat = lat
                if (lat > maxLat) maxLat = lat
                if (lng < minLng) minLng = lng
                if (lng > maxLng) maxLng = lng
                i += 2
            }
        }
    }
    return CountryPolygon.Bbox(minLat, minLng, maxLat, maxLng)
}
