package de.wetterapp.mobile.data

import com.google.gson.annotations.SerializedName

data class HealthResponse(
    val status: String? = null,
    val version: String? = null,
)

data class RadarMetadata(
    val provider: String? = null,
    @SerializedName("latest_frame_utc") val latestFrameUtc: String? = null,
    val frames: List<RadarFrame> = emptyList(),
    @SerializedName("frame_order") val frameOrder: String? = null,
    @SerializedName("tile_url_template") val tileUrlTemplate: String? = null,
    @SerializedName("min_zoom") val minZoom: Int? = null,
    @SerializedName("max_zoom") val maxZoom: Int? = null,
    @SerializedName("tile_size_pixels") val tileSizePixels: Int? = null,
    val attribution: String? = null,
)

data class RadarFrame(
    @SerializedName("frame_id") val frameId: String? = null,
    @SerializedName("timestamp_utc") val timestampUtc: String? = null,
    @SerializedName("tile_url") val tileUrl: String? = null,
)

data class WeatherForecastResponse(
    val status: String? = null,
    val provider: String? = null,
    @SerializedName("model_selection") val modelSelection: String? = null,
    @SerializedName("model_note") val modelNote: String? = null,
    @SerializedName("probability_source") val probabilitySource: String? = null,
    val attribution: String? = null,
    @SerializedName("attribution_url") val attributionUrl: String? = null,
    @SerializedName("requested_latitude") val requestedLatitude: Double? = null,
    @SerializedName("requested_longitude") val requestedLongitude: Double? = null,
    val timezone: String? = null,
    @SerializedName("timezone_abbreviation") val timezoneAbbreviation: String? = null,
    @SerializedName("fetched_at_utc") val fetchedAtUtc: String? = null,
    val cache: WeatherCacheMetadata? = null,
    val current: CurrentWeather? = null,
    val hourly: List<HourlyWeather> = emptyList(),
    val daily: List<DailyWeather> = emptyList(),
)

data class WeatherCacheMetadata(
    val status: String? = null,
    @SerializedName("data_age_seconds") val dataAgeSeconds: Long? = null,
)

data class CurrentWeather(
    @SerializedName("time_utc") val timeUtc: String? = null,
    @SerializedName("temperature_c") val temperatureC: Double? = null,
    @SerializedName("apparent_temperature_c") val apparentTemperatureC: Double? = null,
    @SerializedName("relative_humidity_percent") val relativeHumidityPercent: Double? = null,
    @SerializedName("precipitation_mm") val precipitationMm: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null,
    @SerializedName("cloud_cover_percent") val cloudCoverPercent: Double? = null,
    @SerializedName("pressure_msl_hpa") val pressureMslHpa: Double? = null,
    @SerializedName("wind_speed_kmh") val windSpeedKmh: Double? = null,
    @SerializedName("wind_direction_degrees") val windDirectionDegrees: Double? = null,
    @SerializedName("wind_gusts_kmh") val windGustsKmh: Double? = null,
)

data class HourlyWeather(
    @SerializedName("time_utc") val timeUtc: String? = null,
    @SerializedName("temperature_c") val temperatureC: Double? = null,
    @SerializedName("apparent_temperature_c") val apparentTemperatureC: Double? = null,
    @SerializedName("relative_humidity_percent") val relativeHumidityPercent: Double? = null,
    @SerializedName("precipitation_probability_percent") val precipitationProbabilityPercent: Double? = null,
    @SerializedName("precipitation_mm") val precipitationMm: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null,
    @SerializedName("cloud_cover_percent") val cloudCoverPercent: Double? = null,
    @SerializedName("wind_speed_kmh") val windSpeedKmh: Double? = null,
    @SerializedName("wind_direction_degrees") val windDirectionDegrees: Double? = null,
    @SerializedName("wind_gusts_kmh") val windGustsKmh: Double? = null,
)

data class DailyWeather(
    @SerializedName("date_local") val dateLocal: String? = null,
    @SerializedName("temperature_max_c") val temperatureMaxC: Double? = null,
    @SerializedName("temperature_min_c") val temperatureMinC: Double? = null,
    @SerializedName("precipitation_probability_max_percent") val precipitationProbabilityMaxPercent: Double? = null,
    @SerializedName("precipitation_sum_mm") val precipitationSumMm: Double? = null,
    @SerializedName("sunrise_utc") val sunriseUtc: String? = null,
    @SerializedName("sunset_utc") val sunsetUtc: String? = null,
    @SerializedName("sunshine_duration_seconds") val sunshineDurationSeconds: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null,
    @SerializedName("wind_speed_max_kmh") val windSpeedMaxKmh: Double? = null,
    @SerializedName("wind_gusts_max_kmh") val windGustsMaxKmh: Double? = null,
)

data class NowcastMetadata(
    @SerializedName("run_id") val runId: String? = null,
    @SerializedName("analysis_time_utc") val analysisTimeUtc: String? = null,
    @SerializedName("generated_at_utc") val generatedAtUtc: String? = null,
    @SerializedName("data_age_seconds") val dataAgeSeconds: Long? = null,
    val status: String? = null,
    val deterministic: Boolean? = null,
    val motion: MotionSummary? = null,
    @SerializedName("motion_units") val motionUnits: String? = null,
    @SerializedName("motion_speed_cap_kmh") val motionSpeedCapKmh: Double? = null,
    val frames: List<NowcastFrame> = emptyList(),
    @SerializedName("tile_url_template") val tileUrlTemplate: String? = null,
    @SerializedName("min_zoom") val minZoom: Int? = null,
    @SerializedName("max_zoom") val maxZoom: Int? = null,
    @SerializedName("tile_size_pixels") val tileSizePixels: Int? = null,
    val attribution: String? = null,
)

data class NowcastFrame(
    @SerializedName("lead_minutes") val leadMinutes: Int = 0,
    val kind: String? = null,
    @SerializedName("valid_time_utc") val validTimeUtc: String? = null,
    @SerializedName("tile_url") val tileUrl: String? = null,
)

data class MotionSummary(
    @SerializedName("capped_vector_fraction") val cappedVectorFraction: Double? = null,
    @SerializedName("median_east_kmh") val medianEastKmh: Double? = null,
    @SerializedName("median_north_kmh") val medianNorthKmh: Double? = null,
    @SerializedName("median_speed_kmh") val medianSpeedKmh: Double? = null,
    @SerializedName("p95_speed_kmh") val p95SpeedKmh: Double? = null,
)

data class NowcastPointResponse(
    val provider: String? = null,
    @SerializedName("run_id") val runId: String? = null,
    val coordinates: Coordinates? = null,
    @SerializedName("analysis_time_utc") val analysisTimeUtc: String? = null,
    @SerializedName("generated_at_utc") val generatedAtUtc: String? = null,
    @SerializedName("data_age_seconds") val dataAgeSeconds: Long? = null,
    val observation: PrecipitationSample? = null,
    val predictions: List<PrecipitationSample> = emptyList(),
    @SerializedName("rain_event") val rainEvent: RainEvent? = null,
    val model: ModelQuality? = null,
    val quality: DataQuality? = null,
    val attribution: String? = null,
)

data class Coordinates(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
)

data class PrecipitationSample(
    @SerializedName("lead_minutes") val leadMinutes: Int = 0,
    @SerializedName("valid_time_utc") val validTimeUtc: String? = null,
    @SerializedName("precipitation_rate_mm_h") val precipitationRateMmH: Double? = null,
    val kind: String? = null,
)

data class RainEvent(
    val status: String? = null,
    @SerializedName("start_status") val startStatus: String? = null,
    @SerializedName("end_status") val endStatus: String? = null,
    @SerializedName("start_in_minutes") val startInMinutes: Int? = null,
    @SerializedName("end_in_minutes") val endInMinutes: Int? = null,
)

data class ModelQuality(
    val name: String? = null,
    val deterministic: Boolean? = null,
    val motion: MotionSummary? = null,
    @SerializedName("motion_units") val motionUnits: String? = null,
    @SerializedName("motion_speed_cap_kmh") val motionSpeedCapKmh: Double? = null,
    @SerializedName("growth_decay_or_new_cells") val growthDecayOrNewCells: Boolean? = null,
    @SerializedName("probability_or_confidence") val probabilityOrConfidence: Double? = null,
)

data class DataQuality(
    val status: String? = null,
    val uncertainty: String? = null,
    @SerializedName("motion_capped_vector_fraction") val motionCappedVectorFraction: Double? = null,
    val notes: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
    @SerializedName("missing_lead_minutes") val missingLeadMinutes: List<Int> = emptyList(),
)

data class PointSelection(val latitude: Double, val longitude: Double) {
    init {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Breitengrad muss zwischen -90 und 90 liegen." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Längengrad muss zwischen -180 und 180 liegen." }
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val backendUrl: String = "http://192.168.2.127:8000",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radarOpacity: Float = 0.78f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val refreshIntervalMinutes: Int = 5,
    val automaticLocationEnabled: Boolean = false,
)
