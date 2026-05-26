package com.fahrnerlabs.nomadtrack.data.geocoding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeoJsonCountryParserTest {

    @Test
    fun parsesPolygonFeature() {
        val polys = parseCountryGeoJson(SQUARE_POLYGON_GEOJSON)
        assertEquals(1, polys.size)
        val poly = polys.single()
        assertEquals("AA", poly.isoCode)
        assertTrue(poly.contains(latitude = 5.0, longitude = 5.0))
        assertFalse(poly.contains(latitude = 50.0, longitude = 50.0))
    }

    @Test
    fun parsesMultiPolygonFeature() {
        val polys = parseCountryGeoJson(MULTIPOLYGON_GEOJSON)
        val poly = polys.single()
        assertEquals("BB", poly.isoCode)
        assertEquals(2, poly.parts.size)
        assertTrue(poly.contains(latitude = 2.0, longitude = 2.0))
        assertTrue(poly.contains(latitude = 22.0, longitude = 22.0))
        assertFalse(poly.contains(latitude = 12.0, longitude = 12.0))
    }

    @Test
    fun skipsFeatureWithDisputedIsoCode() {
        val polys = parseCountryGeoJson(DISPUTED_ISO_GEOJSON)
        assertTrue(polys.isEmpty())
    }

    @Test
    fun fallsBackToIsoA2Eh() {
        val polys = parseCountryGeoJson(EH_FALLBACK_GEOJSON)
        assertEquals("XK", polys.single().isoCode)
    }

    private companion object {
        const val SQUARE_POLYGON_GEOJSON = """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": { "ISO_A2": "AA" },
              "geometry": {
                "type": "Polygon",
                "coordinates": [[[0,0],[10,0],[10,10],[0,10],[0,0]]]
              }
            }
          ]
        }
        """
        const val MULTIPOLYGON_GEOJSON = """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": { "ISO_A2": "BB" },
              "geometry": {
                "type": "MultiPolygon",
                "coordinates": [
                  [[[0,0],[5,0],[5,5],[0,5],[0,0]]],
                  [[[20,20],[25,20],[25,25],[20,25],[20,20]]]
                ]
              }
            }
          ]
        }
        """
        const val DISPUTED_ISO_GEOJSON = """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": { "ISO_A2": "-99", "ISO_A2_EH": "-99" },
              "geometry": {
                "type": "Polygon",
                "coordinates": [[[0,0],[1,0],[1,1],[0,1],[0,0]]]
              }
            }
          ]
        }
        """
        const val EH_FALLBACK_GEOJSON = """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": { "ISO_A2": "-99", "ISO_A2_EH": "XK" },
              "geometry": {
                "type": "Polygon",
                "coordinates": [[[0,0],[1,0],[1,1],[0,1],[0,0]]]
              }
            }
          ]
        }
        """
    }
}
