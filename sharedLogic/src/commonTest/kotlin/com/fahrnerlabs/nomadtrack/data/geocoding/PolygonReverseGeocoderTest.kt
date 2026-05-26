package com.fahrnerlabs.nomadtrack.data.geocoding

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PolygonReverseGeocoderTest {

    @Test
    fun returnsCodeWhenPointInsideSquarePolygon() = runTest {
        val geocoder = geocoderOf(square(iso = "AA", minLng = 0.0, minLat = 0.0, maxLng = 10.0, maxLat = 10.0))
        assertEquals("AA", geocoder.resolveCountryCode(latitude = 5.0, longitude = 5.0))
    }

    @Test
    fun returnsNullOutsideBbox() = runTest {
        val geocoder = geocoderOf(square(iso = "AA", minLng = 0.0, minLat = 0.0, maxLng = 10.0, maxLat = 10.0))
        assertNull(geocoder.resolveCountryCode(latitude = 50.0, longitude = 50.0))
    }

    @Test
    fun pointInsideHoleIsExcluded() = runTest {
        val polygon = CountryPolygon(
            isoCode = "AA",
            parts = listOf(
                CountryPolygon.Part(
                    rings = listOf(
                        ringFrom(0.0, 0.0, 10.0, 10.0),
                        ringFrom(4.0, 4.0, 6.0, 6.0),
                    ),
                ),
            ),
            bbox = CountryPolygon.Bbox(minLat = 0.0, minLng = 0.0, maxLat = 10.0, maxLng = 10.0),
        )
        val geocoder = geocoderOf(polygon)
        assertEquals("AA", geocoder.resolveCountryCode(latitude = 1.0, longitude = 1.0))
        assertNull(geocoder.resolveCountryCode(latitude = 5.0, longitude = 5.0))
    }

    @Test
    fun multiPolygonReturnsCodeIfAnyPartContainsPoint() = runTest {
        val east = CountryPolygon.Part(rings = listOf(ringFrom(0.0, 0.0, 5.0, 5.0)))
        val west = CountryPolygon.Part(rings = listOf(ringFrom(20.0, 20.0, 25.0, 25.0)))
        val polygon = CountryPolygon(
            isoCode = "AA",
            parts = listOf(east, west),
            bbox = CountryPolygon.Bbox(minLat = 0.0, minLng = 0.0, maxLat = 25.0, maxLng = 25.0),
        )
        val geocoder = geocoderOf(polygon)
        assertEquals("AA", geocoder.resolveCountryCode(latitude = 2.0, longitude = 2.0))
        assertEquals("AA", geocoder.resolveCountryCode(latitude = 22.0, longitude = 22.0))
        assertNull(geocoder.resolveCountryCode(latitude = 10.0, longitude = 10.0))
    }

    @Test
    fun firstMatchingPolygonWins() = runTest {
        val first = square(iso = "AA", minLng = 0.0, minLat = 0.0, maxLng = 10.0, maxLat = 10.0)
        val second = square(iso = "BB", minLng = 0.0, minLat = 0.0, maxLng = 10.0, maxLat = 10.0)
        val geocoder = geocoderOf(first, second)
        assertEquals("AA", geocoder.resolveCountryCode(latitude = 5.0, longitude = 5.0))
    }

    @Test
    fun loaderIsInvokedOnlyOnce() = runTest {
        var loadCount = 0
        val polygon = square(iso = "AA", minLng = 0.0, minLat = 0.0, maxLng = 10.0, maxLat = 10.0)
        val loader = object : CountryBoundaryLoader {
            override suspend fun load(): List<CountryPolygon> {
                loadCount++
                return listOf(polygon)
            }
        }
        val geocoder = PolygonReverseGeocoder(loader)
        geocoder.resolveCountryCode(1.0, 1.0)
        geocoder.resolveCountryCode(2.0, 2.0)
        geocoder.resolveCountryCode(50.0, 50.0)
        assertEquals(1, loadCount)
    }

    private fun geocoderOf(vararg polygons: CountryPolygon): ReverseGeocoder {
        val loader = object : CountryBoundaryLoader {
            override suspend fun load(): List<CountryPolygon> = polygons.toList()
        }
        return PolygonReverseGeocoder(loader)
    }

    private fun square(iso: String, minLng: Double, minLat: Double, maxLng: Double, maxLat: Double): CountryPolygon =
        CountryPolygon(
            isoCode = iso,
            parts = listOf(CountryPolygon.Part(rings = listOf(ringFrom(minLng, minLat, maxLng, maxLat)))),
            bbox = CountryPolygon.Bbox(minLat = minLat, minLng = minLng, maxLat = maxLat, maxLng = maxLng),
        )

    private fun ringFrom(minLng: Double, minLat: Double, maxLng: Double, maxLat: Double): DoubleArray =
        doubleArrayOf(
            minLng, minLat,
            maxLng, minLat,
            maxLng, maxLat,
            minLng, maxLat,
            minLng, minLat,
        )
}
