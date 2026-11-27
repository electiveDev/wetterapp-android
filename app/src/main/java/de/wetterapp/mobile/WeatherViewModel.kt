package de.wetterapp.mobile

import android.app.Application
import android.content.Context
import android.location.Location
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonParseException
import de.wetterapp.mobile.data.AppSettings
import de.wetterapp.mobile.data.DeviceLocationProvider
import de.wetterapp.mobile.data.HealthResponse
import de.wetterapp.mobile.data.NowcastMetadata
import de.wetterapp.mobile.data.NowcastPointResponse
import de.wetterapp.mobile.data.PointSelection
import de.wetterapp.mobile.data.RadarMetadata
import de.wetterapp.mobile.data.SettingsStore
import de.wetterapp.mobile.data.ThemeMode
import de.wetterapp.mobile.data.WeatherApiFactory
import retrofit2.HttpException
import de.wetterapp.mobile.data.WeatherForecastResponse
import de.wetterapp.mobile.widget.WeatherWidgetScheduler
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppUiState(
    val settings: AppSettings = AppSettings(),
    val radar: RadarMetadata? = null,
    val nowcast: NowcastMetadata? = null,
    val point: NowcastPointResponse? = null,
    val weatherForecast: WeatherForecastResponse? = null,
    val refreshing: Boolean = false,
    val radarError: String? = null,
    val nowcastError: String? = null,
    val weatherError: String? = null,
    val healthResult: Result<HealthResponse>? = null,
    val radarIndex: Int = 0,
    val nowcastIndex: Int = 0,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SettingsStore(application)
    private val _state = MutableStateFlow(AppUiState(settings = store.load()))
    val state: StateFlow<AppUiState> = _state.asStateFlow()
    private var lastAutomaticLocationAttemptMs = 0L
    private var automaticLocationRequestInProgress = false

    init {
        refresh()
    }

    fun refresh() {
        val snapshot = _state.value
        _state.value = snapshot.copy(refreshing = true, radarError = null, nowcastError = null, weatherError = null)
        viewModelScope.launch {
            val api = runCatching { WeatherApiFactory.create(snapshot.settings.backendUrl) }
                .getOrElse {
                    logWeatherFailure("Backend-Konfiguration", it)
                    _state.value = _state.value.copy(
                        refreshing = false,
                        radarError = it.toWeatherErrorMessage(),
                        nowcastError = it.toWeatherErrorMessage(),
                        weatherError = if (snapshot.settings.latitude != null) it.toWeatherErrorMessage() else null,
                    )
                    return@launch
                }
            val latitude = snapshot.settings.latitude
            val longitude = snapshot.settings.longitude
            val selection = when {
                latitude == null && longitude == null -> null
                latitude != null && longitude != null -> runCatching { PointSelection(latitude, longitude) }.getOrElse {
                    logWeatherFailure("Standortauswahl", it)
                    _state.value = _state.value.copy(refreshing = false, nowcastError = it.toWeatherErrorMessage())
                    return@launch
                }
                else -> {
                    _state.value = _state.value.copy(refreshing = false, nowcastError = "Bitte beide Standortkoordinaten festlegen.")
                    return@launch
                }
            }
            val radarCall = async { runCatching { api.radarMetadata() }.onFailure { logWeatherFailure("Radar", it) } }
            val metadataCall = async { runCatching { api.nowcastMetadata() }.onFailure { logWeatherFailure("Nowcast-Metadaten", it) } }
            val pointCall = async {
                if (selection == null) Result.success<NowcastPointResponse?>(null)
                else runCatching { api.nowcastPoint(selection.latitude, selection.longitude) }
                    .onFailure { logWeatherFailure("Nowcast-Punkt", it) }
            }
            val weatherCall = async<Result<WeatherForecastResponse?>> {
                if (selection == null) Result.success(null)
                else runCatching { api.weatherForecast(selection.latitude, selection.longitude) }
                    .onFailure { logWeatherFailure("Wettervorhersage", it) }
            }
            val radarResult = radarCall.await()
            val metadataResult = metadataCall.await()
            val pointResult = pointCall.await()
            val weatherResult = weatherCall.await()
            val previous = _state.value
            _state.value = previous.copy(
                refreshing = false,
                radar = radarResult.getOrNull() ?: previous.radar,
                nowcast = metadataResult.getOrNull() ?: previous.nowcast,
                point = if (selection == null) null else pointResult.getOrNull() ?: previous.point,
                weatherForecast = if (selection == null) null else weatherResult.getOrNull() ?: previous.weatherForecast,
                radarError = radarResult.exceptionOrNull()?.toWeatherErrorMessage(),
                nowcastError = (metadataResult.exceptionOrNull() ?: if (selection == null) null else pointResult.exceptionOrNull())?.toWeatherErrorMessage(),
                weatherError = if (selection == null) null else weatherResult.exceptionOrNull()?.toWeatherErrorMessage(),
                radarIndex = previous.radarIndex.coerceAtMost((radarResult.getOrNull()?.frames?.size ?: previous.radar?.frames?.size ?: 1) - 1).coerceAtLeast(0),
                nowcastIndex = previous.nowcastIndex.coerceAtMost((metadataResult.getOrNull()?.frames?.size ?: previous.nowcast?.frames?.size ?: 1) - 1).coerceAtLeast(0),
            )
        }
    }

    fun refreshAutomaticLocation(context: Context) {
        if (!_state.value.settings.automaticLocationEnabled || !DeviceLocationProvider.hasForegroundPermission(context)) return
        val now = SystemClock.elapsedRealtime()
        if (automaticLocationRequestInProgress ||
            (lastAutomaticLocationAttemptMs != 0L && now - lastAutomaticLocationAttemptMs < LOCATION_REFRESH_MIN_INTERVAL_MS)
        ) return

        lastAutomaticLocationAttemptMs = now
        automaticLocationRequestInProgress = true
        viewModelScope.launch {
            try {
                val location = DeviceLocationProvider.currentOrRecent(context.applicationContext) ?: return@launch
                val current = _state.value.settings
                val shouldUpdate = current.latitude == null || current.longitude == null ||
                    distanceMeters(current.latitude, current.longitude, location) > maxOf(500f, location.accuracy.coerceAtMost(2_500f))
                if (shouldUpdate) {
                    updateSettings(current.copy(latitude = location.latitude, longitude = location.longitude))
                }
            } finally {
                automaticLocationRequestInProgress = false
            }
        }
    }

    private fun distanceMeters(latitude: Double, longitude: Double, location: Location): Float {
        val result = FloatArray(1)
        Location.distanceBetween(latitude, longitude, location.latitude, location.longitude, result)
        return result[0]
    }

    fun updateSettings(settings: AppSettings) {
        require((settings.latitude == null) == (settings.longitude == null)) {
            "Bitte beide Standortkoordinaten festlegen."
        }
        if (settings.latitude != null && settings.longitude != null) {
            PointSelection(settings.latitude, settings.longitude)
        }
        val normalized = settings.copy(
            radarOpacity = settings.radarOpacity.coerceIn(0.15f, 1f),
            refreshIntervalMinutes = settings.refreshIntervalMinutes.coerceIn(1, 60),
        )
        store.save(normalized)
        val old = _state.value.settings
        _state.value = _state.value.copy(settings = normalized)
        if (old.backendUrl != normalized.backendUrl || old.latitude != normalized.latitude || old.longitude != normalized.longitude) {
            WeatherWidgetScheduler.refreshNow(getApplication())
            refresh()
        }
    }

    fun updateLocation(latitude: Double, longitude: Double) {
        updateSettings(_state.value.settings.copy(latitude = latitude, longitude = longitude))
    }

    fun selectRadarFrame(index: Int) {
        _state.value = _state.value.copy(radarIndex = index.coerceAtLeast(0))
    }

    fun selectNowcastFrame(index: Int) {
        _state.value = _state.value.copy(nowcastIndex = index.coerceAtLeast(0))
    }

    fun setTheme(mode: ThemeMode) = updateSettings(_state.value.settings.copy(themeMode = mode))

    fun testBackend(url: String = _state.value.settings.backendUrl) {
        viewModelScope.launch {
            _state.value = _state.value.copy(healthResult = null)
            val result = runCatching { WeatherApiFactory.create(url).health() }
                .onFailure { logWeatherFailure("Health-Prüfung", it) }
            _state.value = _state.value.copy(healthResult = result)
        }
    }

    private companion object {
        const val LOCATION_REFRESH_MIN_INTERVAL_MS = 10 * 60 * 1000L
    }
}

internal fun Throwable.toWeatherErrorMessage(): String = when (this) {
    is java.net.UnknownHostException -> "Backend nicht erreichbar. Netzwerk oder VPN prüfen."
    is java.net.ConnectException -> "Verbindung zum Backend fehlgeschlagen."
    is java.net.SocketTimeoutException -> "Zeitüberschreitung beim Laden der Wetterdaten."
    is HttpException -> "Wetterdaten sind vorübergehend nicht verfügbar."
    is JsonParseException, is IllegalStateException -> "Die Antwort des Backends hat ein unerwartetes Format."
    else -> "Die Wetterdaten konnten nicht geladen werden."
}

private fun logWeatherFailure(source: String, error: Throwable) {
    if (!BuildConfig.DEBUG) return
    val diagnostic = when (error) {
        is HttpException -> "HTTP ${error.code()}"
        is JsonParseException, is IllegalStateException -> {
            val marker = "path " + '$'
            val message = error.message.orEmpty()
            val pathStart = message.indexOf(marker)
            val path = if (pathStart >= 0) {
                message.substring(pathStart + marker.length).takeWhile { it.isLetterOrDigit() || it in "._[]" }
            } else {
                null
            }
            "${error.javaClass.simpleName}${path?.takeIf(String::isNotEmpty)?.let { " at $marker$it" }.orEmpty()}"
        }
        else -> error.javaClass.simpleName
    }
    Log.w("Wetterapp", "$source request failed: $diagnostic")
}
