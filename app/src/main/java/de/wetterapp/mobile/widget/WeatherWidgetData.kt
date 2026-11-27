package de.wetterapp.mobile.widget

import android.content.Context
import com.google.gson.Gson
import de.wetterapp.mobile.data.DailyWeather
import de.wetterapp.mobile.data.WeatherForecastResponse
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.Duration
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class WeatherWidgetDay(
    val dateLocal: String,
    val weatherCode: Int?,
    val highC: Double?,
    val lowC: Double?,
)

internal data class WeatherWidgetSnapshot(
    val currentTemperatureC: Double?,
    val currentWeatherCode: Int?,
    val precipitationProbabilityPercent: Double? = null,
    val windSpeedKmh: Double? = null,
    val windDirectionDegrees: Double? = null,
    val todayHighC: Double?,
    val todayLowC: Double?,
    val nextDays: List<WeatherWidgetDay>,
    val updatedAtMillis: Long,
    val providerDataStale: Boolean,
    val forecastDays: List<WeatherWidgetDay>? = null,
)

internal data class WeatherWidgetSavedState(
    val snapshot: WeatherWidgetSnapshot?,
    val refreshPending: Boolean,
)

internal enum class WeatherWidgetWeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    FREEZING_DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    THUNDERSTORM,
}

internal object WeatherWidgetForecastMapper {
    fun map(response: WeatherForecastResponse, updatedAtMillis: Long): WeatherWidgetSnapshot? {
        val current = response.current
        val daily = response.daily
        if (current == null && daily.isEmpty()) return null

        val zone = runCatching {
            ZoneId.of(response.timezone ?: ZoneId.systemDefault().id)
        }.getOrElse { ZoneId.systemDefault() }
        val currentDate = current?.timeUtc
            ?.let { runCatching { OffsetDateTime.parse(it).toInstant().atZone(zone).toLocalDate() }.getOrNull() }
            ?: Instant.ofEpochMilli(updatedAtMillis).atZone(zone).toLocalDate()
        val currentInstant = current?.timeUtc
            ?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
            ?: Instant.ofEpochMilli(updatedAtMillis)
        val todayIndex = daily.indexOfFirst { it.dateLocal?.let(::parseDate) == currentDate }
        val today = daily.getOrNull(todayIndex)
        val nextDays = daily.asSequence()
            .drop(if (todayIndex >= 0) todayIndex + 1 else 0)
            .filter { day -> day.dateLocal?.let(::parseDate)?.isAfter(currentDate) == true }
            .take(3)
            .mapNotNull(::toWidgetDay)
            .toList()
        val forecastDays = daily.asSequence()
            .filter { day -> day.dateLocal?.let(::parseDate)?.isBefore(currentDate) == false }
            .take(7)
            .mapNotNull(::toWidgetDay)
            .toList()
        val precipitationProbability = response.hourly.asSequence()
            .mapNotNull { hour ->
                val time = hour.timeUtc?.let { runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() }
                val probability = hour.precipitationProbabilityPercent
                    ?.takeIf { it.isFinite() && it in 0.0..100.0 }
                if (time == null || probability == null) null
                else abs(Duration.between(currentInstant, time).toMillis()) to probability
            }
            .minByOrNull { it.first }
            ?.second

        val cacheAge = response.cache?.dataAgeSeconds
        val providerStale = response.cache?.status.equals("stale", ignoreCase = true) ||
            (cacheAge != null && cacheAge > STALE_AFTER_SECONDS)
        return WeatherWidgetSnapshot(
            currentTemperatureC = current?.temperatureC,
            currentWeatherCode = current?.weatherCode,
            precipitationProbabilityPercent = precipitationProbability,
            windSpeedKmh = current?.windSpeedKmh?.takeIf { it.isFinite() && it >= 0.0 },
            windDirectionDegrees = current?.windDirectionDegrees
                ?.takeIf { it.isFinite() && it in 0.0..360.0 }
                ?.rem(360.0),
            todayHighC = today?.temperatureMaxC,
            todayLowC = today?.temperatureMinC,
            nextDays = nextDays,
            updatedAtMillis = updatedAtMillis,
            providerDataStale = providerStale,
            forecastDays = forecastDays,
        )
    }

    private fun toWidgetDay(day: DailyWeather): WeatherWidgetDay? {
        val date = day.dateLocal?.takeIf { parseDate(it) != null } ?: return null
        return WeatherWidgetDay(
            dateLocal = date,
            weatherCode = day.weatherCode,
            highC = day.temperatureMaxC,
            lowC = day.temperatureMinC,
        )
    }

    private fun parseDate(value: String): LocalDate? = runCatching { LocalDate.parse(value) }.getOrNull()

    private const val STALE_AFTER_SECONDS = 90 * 60L
}

internal fun weatherWidgetKind(code: Int?): WeatherWidgetWeatherKind? = when (code) {
    0, 1 -> WeatherWidgetWeatherKind.CLEAR
    2 -> WeatherWidgetWeatherKind.PARTLY_CLOUDY
    3 -> WeatherWidgetWeatherKind.CLOUDY
    45, 48 -> WeatherWidgetWeatherKind.FOG
    51, 53, 55 -> WeatherWidgetWeatherKind.DRIZZLE
    56, 57 -> WeatherWidgetWeatherKind.FREEZING_DRIZZLE
    61, 63, 65, 80, 81, 82 -> WeatherWidgetWeatherKind.RAIN
    66, 67 -> WeatherWidgetWeatherKind.FREEZING_RAIN
    71, 73, 75, 77, 85, 86 -> WeatherWidgetWeatherKind.SNOW
    95, 96, 99 -> WeatherWidgetWeatherKind.THUNDERSTORM
    else -> null
}

internal fun formatWidgetTemperature(valueC: Double?, includeUnit: Boolean = false): String {
    val rounded = valueC?.takeIf { it.isFinite() }?.roundToInt()
        ?: return "–"
    val displayValue = rounded.toString().replaceFirst("-", "−")
    return if (includeUnit) "$displayValue °C" else "$displayValue°"
}

internal fun formatWidgetProbability(value: Double?): String = value
    ?.takeIf { it.isFinite() && it in 0.0..100.0 }
    ?.roundToInt()
    ?.let { "$it%" }
    ?: "–"

internal fun widgetWindArrow(directionDegrees: Double?): String {
    val direction = directionDegrees?.takeIf { it.isFinite() && it in 0.0..360.0 } ?: return "·"
    val arrows = listOf("↑", "↗", "→", "↘", "↓", "↙", "←", "↖")
    return arrows[((direction.rem(360.0) + 22.5) / 45.0).toInt() % arrows.size]
}

internal object WeatherWidgetSnapshotStore {
    private const val PREFS_NAME = "wetterapp_widget"
    private const val KEY_SNAPSHOT = "display_snapshot"
    private const val KEY_REFRESH_PENDING = "refresh_pending"
    private val gson = Gson()

    fun load(context: Context): WeatherWidgetSavedState {
        val preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val snapshot = preferences.getString(KEY_SNAPSHOT, null)?.let { json ->
            runCatching { gson.fromJson(json, WeatherWidgetSnapshot::class.java) }.getOrNull()
        }
        return WeatherWidgetSavedState(
            snapshot = snapshot,
            refreshPending = preferences.getBoolean(KEY_REFRESH_PENDING, false),
        )
    }

    fun save(context: Context, snapshot: WeatherWidgetSnapshot) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SNAPSHOT, gson.toJson(snapshot))
            .putBoolean(KEY_REFRESH_PENDING, false)
            .apply()
    }

    fun markRefreshPending(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_REFRESH_PENDING, true)
            .apply()
    }

    fun markRefreshFailed(context: Context) = markRefreshPending(context)
}
