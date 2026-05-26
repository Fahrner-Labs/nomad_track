package com.fahrnerlabs.nomadtrack.geocoding

import android.content.Context
import com.fahrnerlabs.nomadtrack.data.geocoding.CountryBoundaryLoader
import com.fahrnerlabs.nomadtrack.data.geocoding.CountryPolygon
import com.fahrnerlabs.nomadtrack.data.geocoding.parseCountryGeoJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AssetCountryBoundaryLoader(
    private val context: Context,
    private val assetName: String = DEFAULT_ASSET,
) : CountryBoundaryLoader {

    override suspend fun load(): List<CountryPolygon> = withContext(Dispatchers.IO) {
        context.assets.open(assetName).bufferedReader().use { reader ->
            parseCountryGeoJson(reader.readText())
        }
    }

    private companion object {
        const val DEFAULT_ASSET = "ne_50m_admin_0_countries.geojson"
    }
}
