package com.fahrnerlabs.nomadtrack.map

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahrnerlabs.nomadtrack.ui.util.periodLabel
import com.fahrnerlabs.nomadtrack.viewmodel.MapState
import com.fahrnerlabs.nomadtrack.viewmodel.MapViewModel
import com.fahrnerlabs.nomadtrack.viewmodel.MapWindow
import org.jetbrains.compose.resources.stringResource
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.shell_map_title
import com.fahrnerlabs.nomadtrack.ui.resources.shell_map_window_all_time
import com.fahrnerlabs.nomadtrack.ui.resources.shell_map_window_tax_year
import com.fahrnerlabs.nomadtrack.ui.resources.shell_map_window_this_year
import com.fahrnerlabs.nomadtrack.ui.resources.staydetail_back
import org.koin.compose.viewmodel.koinViewModel
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory

private const val COUNTRY_FILL_LAYER_ID = "country-fill"
private const val COUNTRY_SOURCE_ID = "countries"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onBack: () -> Unit,
    onCountryClick: (countryCode: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val viewModel: MapViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val window by viewModel.window.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.padding(contentPadding),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(Res.string.shell_map_title))
                        Text(
                            text = state.period?.let { periodLabel(it) }.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.staydetail_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                WindowToggle(
                    selected = window,
                    onSelect = viewModel::setWindow,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                MapBox(state = state, onCountryClick = onCountryClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowToggle(
    selected: MapWindow,
    onSelect: (MapWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = MapWindow.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, w ->
            SegmentedButton(
                selected = w == selected,
                onClick = { onSelect(w) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(windowLabel(w))
            }
        }
    }
}

@Composable
private fun windowLabel(window: MapWindow): String = when (window) {
    MapWindow.ThisYear -> stringResource(Res.string.shell_map_window_this_year)
    MapWindow.TaxYear -> stringResource(Res.string.shell_map_window_tax_year)
    MapWindow.AllTime -> stringResource(Res.string.shell_map_window_all_time)
}

@Composable
private fun MapBox(state: MapState, onCountryClick: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapView(context).apply { onCreate(Bundle()) }
    }

    val seaColor = MaterialTheme.colorScheme.surfaceVariant
    val seaArgb = seaColor.toArgb()
    val borderColor = MaterialTheme.colorScheme.outlineVariant.toArgb()
    // Choropleth ramp from the semantic contract (design brief batch 8):
    // crossed limit = error, approaching = amber tertiary, presence tiers =
    // primary ladder, untouched = neutral surface tone. Previously hardcoded
    // light-mode hex that glowed in dark theme.
    val ramp = MapRamp(
        crossed = argbToCssColor(MaterialTheme.colorScheme.error.toArgb()),
        approaching = argbToCssColor(MaterialTheme.colorScheme.tertiary.toArgb()),
        moderate = argbToCssColor(MaterialTheme.colorScheme.primary.toArgb()),
        brief = argbToCssColor(MaterialTheme.colorScheme.primaryContainer.toArgb()),
        touched = argbToCssColor(MaterialTheme.colorScheme.surfaceContainerHighest.toArgb()),
        empty = argbToCssColor(MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()),
    )

    // Forward Compose lifecycle into MapView's own lifecycle so resume/pause work.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    // One-time initialization. This used to live in AndroidView(update = ...),
    // which runs on EVERY recomposition — each pass re-parsed the multi-MB
    // bundled GeoJSON via setStyle and registered ANOTHER click listener (after
    // k recompositions a tap fired k callbacks).
    val currentOnCountryClick by rememberUpdatedState(onCountryClick)
    LaunchedEffect(Unit) {
        mapView.getMapAsync { map ->
            // Lock rotation + tilt — the map is a flat country choropleth, the
            // user gains nothing from a rotated/tilted view and accidental
            // two-finger gestures otherwise scramble the headings.
            map.uiSettings.isRotateGesturesEnabled = false
            map.uiSettings.isTiltGesturesEnabled = false
            // Cap zoom — the bundled GeoJSON is country-level only; deeper zoom
            // just renders giant pixelated polygons, and zooming out past 0
            // shows an unhelpful tiny world.
            map.setMinZoomPreference(0.5)
            map.setMaxZoomPreference(6.0)
            val styleJson = buildMapStyleJson(
                daysByCountry = emptyMap(), // repainted below once data arrives
                seaColorArgb = seaArgb,
                borderColorArgb = borderColor,
                ramp = ramp,
            )
            map.setStyle(Style.Builder().fromJson(styleJson)) {
                map.cameraPosition = org.maplibre.android.camera.CameraPosition.Builder()
                    .target(LatLng(20.0, 0.0))
                    .zoom(0.5)
                    .bearing(0.0)
                    .tilt(0.0)
                    .build()
            }
            map.addOnMapClickListener { latLng ->
                val screenPoint = map.projection.toScreenLocation(latLng)
                val features = map.queryRenderedFeatures(screenPoint, COUNTRY_FILL_LAYER_ID)
                val code = features.firstNotNullOfOrNull { it.getStringProperty("ISO_A2") }
                if (code != null && code != "-99") {
                    currentOnCountryClick(code)
                    true
                } else {
                    false
                }
            }
        }
    }

    // Data-driven repaint: only the fill layer's color expression changes — no
    // style reload, no GeoJSON re-parse. getStyle's callback form waits for the
    // style to finish loading, so an early emission isn't lost.
    LaunchedEffect(state.daysByCountry) {
        // buildFillColorExpression returns a bare color STRING for the empty map
        // (valid inside style JSON, but Expression.Converter only parses arrays).
        val paint = if (state.daysByCountry.isEmpty()) {
            PropertyFactory.fillColor(ramp.empty)
        } else {
            PropertyFactory.fillColor(
                Expression.Converter.convert(buildFillColorExpression(state.daysByCountry, ramp)),
            )
        }
        mapView.getMapAsync { map ->
            map.getStyle { style ->
                style.getLayerAs<FillLayer>(COUNTRY_FILL_LAYER_ID)?.setProperties(paint)
            }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize(),
    )
}

private fun buildMapStyleJson(
    daysByCountry: Map<String, Int>,
    seaColorArgb: Int,
    borderColorArgb: Int,
    ramp: MapRamp,
): String {
    val sea = argbToCssColor(seaColorArgb)
    val border = argbToCssColor(borderColorArgb)
    val fillExpr = buildFillColorExpression(daysByCountry, ramp)
    return """
        {
          "version": 8,
          "sources": {
            "$COUNTRY_SOURCE_ID": {
              "type": "geojson",
              "data": "asset://ne_50m_admin_0_countries.geojson"
            }
          },
          "layers": [
            {
              "id": "background",
              "type": "background",
              "paint": { "background-color": "$sea" }
            },
            {
              "id": "$COUNTRY_FILL_LAYER_ID",
              "type": "fill",
              "source": "$COUNTRY_SOURCE_ID",
              "paint": {
                "fill-color": $fillExpr,
                "fill-outline-color": "$border"
              }
            }
          ]
        }
    """.trimIndent()
}

/**
 * Builds a MapLibre match expression that maps each visited country code to a
 * choropleth color. Countries with no presence fall through to a soft neutral.
 */
private data class MapRamp(
    val crossed: String,
    val approaching: String,
    val moderate: String,
    val brief: String,
    val touched: String,
    val empty: String,
)

private fun buildFillColorExpression(daysByCountry: Map<String, Int>, ramp: MapRamp): String {
    val cases = daysByCountry.entries.joinToString(separator = ",\n") { (code, days) ->
        "\"$code\", \"${chropolethColor(days, ramp)}\""
    }
    val fallback = "\"${ramp.empty}\""
    return if (cases.isEmpty()) {
        fallback
    } else {
        """["match", ["get", "ISO_A2"], $cases, $fallback]"""
    }
}

private fun chropolethColor(days: Int, ramp: MapRamp): String = when {
    days >= 183 -> ramp.crossed // residency threshold crossed — the one red
    days >= 90 -> ramp.approaching
    days >= 30 -> ramp.moderate
    days >= 7 -> ramp.brief
    days >= 1 -> ramp.touched
    else -> ramp.empty
}

private fun argbToCssColor(argb: Int): String {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return "#%02x%02x%02x".format(r, g, b)
}
