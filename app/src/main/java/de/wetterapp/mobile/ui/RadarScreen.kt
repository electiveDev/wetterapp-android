package de.wetterapp.mobile.ui

import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.wetterapp.mobile.AppUiState
import de.wetterapp.mobile.data.AppSettings
import de.wetterapp.mobile.data.NowcastFrame
import de.wetterapp.mobile.data.RadarFrame
import de.wetterapp.mobile.data.formatLocalTime
import de.wetterapp.mobile.data.resolveTileTemplate
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import java.util.Locale

private enum class RadarMode { RADAR, NOWCAST }

@Composable
fun RadarScreen(
    state: AppUiState,
    selectRadarFrame: (Int) -> Unit,
    selectNowcastFrame: (Int) -> Unit,
    updateSettings: (AppSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(RadarMode.NOWCAST) }
    var playing by remember { mutableStateOf(true) }
    val radarFrames = state.radar?.frames.orEmpty()
    val nowcastFrames = state.nowcast?.frames.orEmpty()
    val frameCount = if (mode == RadarMode.RADAR) radarFrames.size else nowcastFrames.size
    val selectedIndex = if (mode == RadarMode.RADAR) state.radarIndex else state.nowcastIndex
    val selectedRadar = radarFrames.getOrNull(selectedIndex)
    val selectedNowcast = nowcastFrames.getOrNull(selectedIndex)
    val rasterUrl = when (mode) {
        RadarMode.RADAR -> selectedRadar?.let { radarTileUrl(state, it) }
        RadarMode.NOWCAST -> selectedNowcast?.let { nowcastTileUrl(state, it) }
    }
    val frameTimestamp = when (mode) {
        RadarMode.RADAR -> selectedRadar?.timestampUtc
        RadarMode.NOWCAST -> selectedNowcast?.validTimeUtc
    }
    val (zoomMin, zoomMax, tileSize) = when (mode) {
        RadarMode.RADAR -> Triple(state.radar?.minZoom, state.radar?.maxZoom, state.radar?.tileSizePixels ?: 256)
        RadarMode.NOWCAST -> Triple(state.nowcast?.minZoom, state.nowcast?.maxZoom, state.nowcast?.tileSizePixels ?: 256)
    }
    val tileAttribution = (if (mode == RadarMode.NOWCAST) state.nowcast?.attribution else state.radar?.attribution)
        ?: state.radar?.attribution
        ?: state.point?.attribution
        ?: "DWD RADOLAN · CC BY 4.0"

    LaunchedEffect(playing, frameCount, mode, selectedIndex) {
        if (!playing || frameCount < 2) return@LaunchedEffect
        delay(850)
        val newestFirst = mode == RadarMode.RADAR && state.radar?.frameOrder.equals("newest_first", true)
        val next = if (newestFirst) (selectedIndex - 1 + frameCount) % frameCount else (selectedIndex + 1) % frameCount
        if (mode == RadarMode.RADAR) selectRadarFrame(next) else selectNowcastFrame(next)
    }

    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { WeatherMapView(context) }
    var mapLoadFailed by remember(mapView) { mutableStateOf(false) }
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        when {
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) -> { mapView.onStart(); mapView.onResume() }
            lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) -> mapView.onStart()
        }
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    mapView.onPointSelected = { latitude, longitude ->
        updateSettings(state.settings.copy(latitude = latitude, longitude = longitude))
    }
    mapView.onMapLoadFailed = { mapLoadFailed = true }
    mapView.onMapLoaded = { mapLoadFailed = false }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(selected = mode == RadarMode.RADAR, onClick = { mode = RadarMode.RADAR; playing = false }, label = { Text("Messungen") })
            FilterChip(selected = mode == RadarMode.NOWCAST, onClick = { mode = RadarMode.NOWCAST; playing = true }, label = { Text("Regenprognose") })
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    view.setSelectedPoint(state.settings.latitude, state.settings.longitude)
                    view.setRasterFrame(
                        urlTemplate = rasterUrl,
                        minZoom = zoomMin,
                        maxZoom = zoomMax,
                        tileSize = tileSize,
                        opacity = state.settings.radarOpacity,
                    )
                },
            )
            Card(
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                    Text(
                        when {
                            mode == RadarMode.NOWCAST && selectedNowcast?.kind.equals("observation", true) -> "Messung · jetzt"
                            mode == RadarMode.NOWCAST -> "Prognose · +${selectedNowcast?.leadMinutes ?: 0} min"
                            else -> "Radar"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(frameTimestamp?.let(::formatLocalTime) ?: "Zeitpunkt nicht verfügbar", style = MaterialTheme.typography.titleSmall)
                }
            }
            if (rasterUrl == null) {
                Card(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
                ) {
                    Text(
                        when {
                            state.refreshing && mode == RadarMode.RADAR && radarFrames.isEmpty() -> "Radar wird geladen."
                            state.refreshing && mode == RadarMode.NOWCAST && nowcastFrames.isEmpty() -> "Vorhersage wird geladen."
                            mode == RadarMode.RADAR && state.radarError != null -> "Radar derzeit nicht verfügbar."
                            mode == RadarMode.NOWCAST && state.nowcastError != null -> "Vorhersage derzeit nicht verfügbar."
                            mode == RadarMode.NOWCAST && nowcastFrames.isEmpty() -> "Vorhersage noch nicht verfügbar."
                            else -> "Für diesen Zeitpunkt ist keine Karte verfügbar."
                        },
                        Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Card(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (mode == RadarMode.NOWCAST) when {
                                selectedNowcast?.kind.equals("observation", true) -> "Jetzt"
                                selectedNowcast != null -> "+${selectedNowcast.leadMinutes} Min"
                                else -> "–"
                            }
                            else frameTimestamp?.let(::formatLocalTime)?.let { "$it Uhr" } ?: "Zeitpunkt unbekannt",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text("  ·  ${if (mode == RadarMode.NOWCAST && selectedNowcast?.kind.equals("prediction", true)) "Prognose" else "Messung"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        androidx.compose.material3.IconButton(onClick = {
                            if (!playing && mode == RadarMode.RADAR && state.radar?.frameOrder.equals("newest_first", true) && selectedIndex == 0 && frameCount > 1) {
                                selectRadarFrame(frameCount - 1)
                            }
                            playing = !playing
                        }, enabled = frameCount > 1) {
                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Animation pausieren" else "Animation starten")
                        }
                    }
                    Slider(
                        value = selectedIndex.coerceAtMost((frameCount - 1).coerceAtLeast(0)).toFloat(),
                        onValueChange = { value ->
                            playing = false
                            if (mode == RadarMode.RADAR) selectRadarFrame(value.toInt()) else selectNowcastFrame(value.toInt())
                        },
                        valueRange = 0f..(frameCount - 1).coerceAtLeast(1).toFloat(),
                        enabled = frameCount > 1,
                        modifier = Modifier.height(32.dp),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (frameCount == 0) "Keine Zeitpunkte" else "${selectedIndex + 1} / $frameCount", style = MaterialTheme.typography.labelSmall)
                        Text("Transparenz", style = MaterialTheme.typography.labelSmall)
                        Text("${(state.settings.radarOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    }
                    Slider(
                        value = state.settings.radarOpacity,
                        onValueChange = { updateSettings(state.settings.copy(radarOpacity = it)) },
                        valueRange = 0.15f..1f,
                        modifier = Modifier.height(30.dp),
                    )
                    RainLegend()
                }
            }
            if (mapLoadFailed) {
                Card(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Text(
                        "Die Karte konnte nicht vollständig geladen werden. Prüfe die Internetverbindung.",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Text(
            "$tileAttribution  ·  Karte © OpenStreetMap-Mitwirkende / OpenFreeMap",
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RainLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Regenstärke · mm/h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            listOf(
                ColorBand("≤0,5", 0xFFB8F3F2),
                ColorBand("0,5–2", 0xFF55DDE5),
                ColorBand("2–5", 0xFF36A5F5),
                ColorBand("5–10", 0xFF2C5FE8),
                ColorBand("10–25", 0xFF7A3FDB),
                ColorBand("25–50", 0xFFD735B8),
                ColorBand("50–100", 0xFFE94839),
                ColorBand(">100", 0xFFFF9800),
            ).forEach { band ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.size(width = 20.dp, height = 8.dp).background(androidx.compose.ui.graphics.Color(band.color), RoundedCornerShape(4.dp)))
                    Text(band.name, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
    }
}

private data class ColorBand(val name: String, val color: Long)

private fun radarTileUrl(state: AppUiState, frame: RadarFrame): String? = resolveTileTemplate(
    backendUrl = state.settings.backendUrl,
    frameTileUrl = frame.tileUrl,
    endpointTemplate = state.radar?.tileUrlTemplate,
    replacements = frame.frameId?.let { mapOf("timestamp" to it) }.orEmpty(),
)

private fun nowcastTileUrl(state: AppUiState, frame: NowcastFrame): String? = resolveTileTemplate(
    backendUrl = state.settings.backendUrl,
    frameTileUrl = frame.tileUrl,
    endpointTemplate = state.nowcast?.tileUrlTemplate,
    replacements = buildMap {
        state.nowcast?.runId?.let { put("run_id", it) }
        put("lead_minutes", frame.leadMinutes.toString())
    },
)

private class WeatherMapView(context: Context) : MapView(context) {
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private var overlay: MapOverlay? = null
    private var appliedOverlay: MapOverlay? = null
    private var selectedPoint: LatLng? = null
    var onPointSelected: ((Double, Double) -> Unit)? = null
    var onMapLoadFailed: (() -> Unit)? = null
    var onMapLoaded: (() -> Unit)? = null

    init {
        onCreate(Bundle())
        addOnDidFailLoadingMapListener { _ -> onMapLoadFailed?.invoke() }
        getMapAsync { mapLibreMap ->
            map = mapLibreMap
            mapLibreMap.uiSettings.isCompassEnabled = true
            mapLibreMap.uiSettings.isRotateGesturesEnabled = false
            mapLibreMap.addOnMapClickListener { coordinate ->
                selectedPoint = coordinate
                onPointSelected?.invoke(coordinate.latitude, coordinate.longitude)
                style?.let(::updateMarker)
                true
            }
            mapLibreMap.setStyle(Style.Builder().fromUri("https://tiles.openfreemap.org/styles/liberty")) { loadedStyle ->
                onMapLoaded?.invoke()
                style = loadedStyle
                mapLibreMap.cameraPosition = CameraPosition.Builder()
                    .target(selectedPoint ?: LatLng(51.1657, 10.4515))
                    .zoom(if (selectedPoint == null) 4.5 else 5.2)
                    .build()
                updateMarker(loadedStyle)
                overlay?.let(::applyOverlay)
            }
        }
    }

    fun setSelectedPoint(latitude: Double?, longitude: Double?) {
        selectedPoint = if (latitude != null && longitude != null) LatLng(latitude, longitude) else null
        style?.let(::updateMarker)
    }

    fun setRasterFrame(urlTemplate: String?, minZoom: Int?, maxZoom: Int?, tileSize: Int, opacity: Float) {
        overlay = urlTemplate?.let { MapOverlay(it, minZoom, maxZoom, tileSize, opacity) }
        overlay?.let(::applyOverlay) ?: removeOverlay()
    }

    private fun applyOverlay(value: MapOverlay) {
        val currentStyle = style ?: return
        if (overlay?.urlTemplate != value.urlTemplate) overlay = value
        val layerId = "wetterapp-radar-layer"
        val sourceId = "wetterapp-radar-source"
        val previous = appliedOverlay
        if (previous != null && previous.urlTemplate == value.urlTemplate && previous.minZoom == value.minZoom && previous.maxZoom == value.maxZoom && previous.tileSize == value.tileSize) {
            currentStyle.getLayerAs<RasterLayer>(layerId)?.setProperties(PropertyFactory.rasterOpacity(value.opacity))
            appliedOverlay = value
            return
        }
        runCatching {
            currentStyle.getLayer(layerId)?.let(currentStyle::removeLayer)
            currentStyle.getSource(sourceId)?.let(currentStyle::removeSource)
            val tiles = TileSet("2.2.0", value.urlTemplate).apply {
                value.minZoom?.let { minZoom = it.toFloat() }
                value.maxZoom?.let { maxZoom = it.toFloat() }
            }
            currentStyle.addSource(RasterSource(sourceId, tiles, value.tileSize))
            currentStyle.addLayer(
                RasterLayer(layerId, sourceId).withProperties(
                    PropertyFactory.rasterOpacity(value.opacity),
                    PropertyFactory.rasterFadeDuration(0f),
                ),
            )
            appliedOverlay = value
        }
    }

    private fun removeOverlay() {
        val currentStyle = style ?: return
        runCatching {
            currentStyle.getLayer("wetterapp-radar-layer")?.let(currentStyle::removeLayer)
            currentStyle.getSource("wetterapp-radar-source")?.let(currentStyle::removeSource)
            appliedOverlay = null
        }
    }

    private fun updateMarker(currentStyle: Style) {
        val point = selectedPoint
        if (point == null) {
            currentStyle.getLayer("wetterapp-location-marker")?.let(currentStyle::removeLayer)
            currentStyle.getSource("wetterapp-location-source")?.let(currentStyle::removeSource)
            return
        }
        val marker = Feature.fromGeometry(Point.fromLngLat(point.longitude, point.latitude))
        val source = currentStyle.getSourceAs<GeoJsonSource>("wetterapp-location-source")
        if (source == null) {
            currentStyle.addSource(GeoJsonSource("wetterapp-location-source", marker))
            currentStyle.addLayer(
                CircleLayer("wetterapp-location-marker", "wetterapp-location-source").withProperties(
                    PropertyFactory.circleRadius(8f),
                    PropertyFactory.circleColor("#F59E0B"),
                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                    PropertyFactory.circleStrokeWidth(2f),
                ),
            )
        } else {
            source.setGeoJson(marker)
        }
    }

    private data class MapOverlay(
        val urlTemplate: String,
        val minZoom: Int?,
        val maxZoom: Int?,
        val tileSize: Int,
        val opacity: Float,
    )
}

private fun String.formatNumber(): String = String.format(Locale.GERMANY, "%.1f", this.toDoubleOrNull() ?: 0.0)
