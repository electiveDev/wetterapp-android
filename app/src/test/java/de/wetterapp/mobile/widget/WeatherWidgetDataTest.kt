package de.wetterapp.mobile.widget

import de.wetterapp.mobile.data.CurrentWeather
import de.wetterapp.mobile.data.DailyWeather
import de.wetterapp.mobile.data.WeatherCacheMetadata
import de.wetterapp.mobile.data.WeatherForecastResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WeatherWidgetDataTest {
    @Test
    fun mapsCurrentAndTodayThenOnlyNextThreeDays() {
        val updatedAt = Instant.parse("2026-10-18T10:15:00Z").toEpochMilli()
        val response = WeatherForecastResponse(
            timezone = "Europe/Berlin",
            current = CurrentWeather(
                timeUtc = "2026-10-18T10:00:00Z",
                temperatureC = 10.4,
                weatherCode = 3,
            ),
            daily = listOf(
                day("2026-10-18", max = 12.0, min = 6.0, code = 3),
                day("2026-10-19", max = 11.0, min = 5.0, code = 2),
                day("2026-10-20", max = 14.0, min = 4.0, code = 0),
                day("2026-10-21", max = 10.0, min = 7.0, code = 61),
                day("2026-10-22", max = 9.0, min = 3.0, code = 71),
            ),
        )

        val snapshot = requireNotNull(WeatherWidgetForecastMapper.map(response, updatedAt))

        assertEquals(10.4, snapshot.currentTemperatureC!!, 0.0)
        assertEquals(12.0, snapshot.todayHighC!!, 0.0)
        assertEquals(6.0, snapshot.todayLowC!!, 0.0)
        assertEquals(listOf("2026-10-19", "2026-10-20", "2026-10-21"), snapshot.nextDays.map { it.dateLocal })
        assertEquals(updatedAt, snapshot.updatedAtMillis)
        assertFalse(snapshot.providerDataStale)
    }

    @Test
    fun missingValuesStayMissingAndStaleProviderStateIsPreserved() {
        val response = WeatherForecastResponse(
            timezone = "Europe/Berlin",
            current = CurrentWeather(timeUtc = "2026-10-18T10:00:00Z"),
            cache = WeatherCacheMetadata(status = "stale", dataAgeSeconds = 7_200),
            daily = listOf(
                day("2026-10-18", max = null, min = null, code = null),
                day("2026-10-19", max = null, min = null, code = null),
            ),
        )

        val snapshot = requireNotNull(
            WeatherWidgetForecastMapper.map(response, Instant.parse("2026-10-18T10:15:00Z").toEpochMilli()),
        )

        assertNull(snapshot.currentTemperatureC)
        assertNull(snapshot.currentWeatherCode)
        assertNull(snapshot.todayHighC)
        assertNull(snapshot.todayLowC)
        assertEquals("2026-10-19", snapshot.nextDays.single().dateLocal)
        assertTrue(snapshot.providerDataStale)
    }

    @Test
    fun doesNotCreateSnapshotWithoutCurrentOrDailyData() {
        assertNull(WeatherWidgetForecastMapper.map(WeatherForecastResponse(), 0))
    }

    @Test
    fun mapsWeatherCodesAndLeavesUnknownCodesUnclassified() {
        assertEquals(WeatherWidgetWeatherKind.CLEAR, weatherWidgetKind(0))
        assertEquals(WeatherWidgetWeatherKind.PARTLY_CLOUDY, weatherWidgetKind(2))
        assertEquals(WeatherWidgetWeatherKind.FOG, weatherWidgetKind(45))
        assertEquals(WeatherWidgetWeatherKind.FREEZING_DRIZZLE, weatherWidgetKind(56))
        assertEquals(WeatherWidgetWeatherKind.RAIN, weatherWidgetKind(82))
        assertEquals(WeatherWidgetWeatherKind.SNOW, weatherWidgetKind(85))
        assertEquals(WeatherWidgetWeatherKind.THUNDERSTORM, weatherWidgetKind(99))
        assertNull(weatherWidgetKind(null))
        assertNull(weatherWidgetKind(999))
    }

    @Test
    fun formatsRealTemperaturesAndKeepsMissingValuesBlank() {
        assertEquals("10 °C", formatWidgetTemperature(10.4, includeUnit = true))
        assertEquals("−4°", formatWidgetTemperature(-3.6))
        assertEquals("–", formatWidgetTemperature(null))
        assertEquals("–", formatWidgetTemperature(Double.NaN, includeUnit = true))
    }

    private fun day(date: String, max: Double?, min: Double?, code: Int?) = DailyWeather(
        dateLocal = date,
        temperatureMaxC = max,
        temperatureMinC = min,
        weatherCode = code,
    )
}
