package de.wetterapp.mobile.data

import com.google.gson.Gson
import de.wetterapp.mobile.toWeatherErrorMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class WeatherLogicTest {
    @Test
    fun `normalizes backend address without embedding credentials`() {
        assertEquals("http://192.168.2.127:8000/", normalizeBackendUrl(" http://192.168.2.127:8000 "))
        assertThrows(IllegalArgumentException::class.java) { normalizeBackendUrl("http://user:secret@example.org") }
    }

    @Test
    fun `rejects invalid coordinates and accepts geographic boundaries`() {
        assertEquals(PointSelection(90.0, 180.0), PointSelection(90.0, 180.0))
        assertThrows(IllegalArgumentException::class.java) { PointSelection(90.01, 0.0) }
        assertThrows(IllegalArgumentException::class.java) { PointSelection(0.0, -180.01) }
        assertThrows(IllegalArgumentException::class.java) { PointSelection(Double.NaN, 0.0) }
    }

    @Test
    fun `does not assume a location before the user selects one`() {
        assertNull(AppSettings().latitude)
        assertNull(AppSettings().longitude)
    }

    @Test
    fun `tile paths come from metadata and stay on configured backend origin`() {
        val result = resolveTileTemplate(
            backendUrl = "http://192.168.2.127:8000",
            frameTileUrl = null,
            endpointTemplate = "/api/v1/nowcast/tiles/{run_id}/{lead_minutes}/{z}/{x}/{y}.png",
            replacements = mapOf("run_id" to "run-abc", "lead_minutes" to "30"),
        )
        assertEquals("http://192.168.2.127:8000/api/v1/nowcast/tiles/run-abc/30/{z}/{x}/{y}.png", result)

        val external = resolveTileTemplate(
            backendUrl = "http://192.168.2.127:8000",
            frameTileUrl = "https://tiles.example.org/{z}/{x}/{y}.png",
            endpointTemplate = null,
            replacements = emptyMap(),
        )
        assertNull(external)
        assertNull(resolveTileTemplate("http://192.168.2.127:8000", "/incomplete/{z}/{x}.png", null, emptyMap()))
        assertNull(
            resolveTileTemplate(
                "http://192.168.2.127:8000",
                "/api/v1/radar/tiles/{style}/{z}/{x}/{y}.png",
                null,
                emptyMap(),
            ),
        )
    }

    @Test
    fun `api model keeps observation and predictions distinct and does not invent probability`() {
        val json = """
            {
              "provider":"DWD RADOLAN RY",
              "run_id":"anonymized-run",
              "analysis_time_utc":"2026-01-01T10:00:00Z",
              "observation":{"lead_minutes":0,"valid_time_utc":"2026-01-01T10:00:00Z","precipitation_rate_mm_h":0.0,"kind":"observation"},
              "predictions":[{"lead_minutes":5,"valid_time_utc":"2026-01-01T10:05:00Z","precipitation_rate_mm_h":0.0,"kind":"prediction"}],
              "rain_event":{"status":"no_rain_expected","start_status":"not_in_horizon","end_status":"not_applicable","start_in_minutes":null,"end_in_minutes":null},
              "model":{
                "name":"pySTEPS Farneback optical flow + semilagrangian extrapolation",
                "deterministic":true,
                "motion":{"capped_vector_fraction":0.0,"median_east_kmh":0.0,"median_north_kmh":0.1,"median_speed_kmh":0.4,"p95_speed_kmh":69.5},
                "motion_units":"east/north km/h; 1-km cells per 5-minute RADOLAN step",
                "motion_speed_cap_kmh":120.0,
                "growth_decay_or_new_cells":false,
                "probability_or_confidence":null
              },
              "quality":{"status":"fresh","uncertainty":"Increases with lead time","motion_capped_vector_fraction":0.0,"notes":[],"limitations":["Advection only"],"missing_lead_minutes":[]}
            }
        """.trimIndent()
        val model = Gson().fromJson(json, NowcastPointResponse::class.java)
        assertEquals("observation", model.observation?.kind)
        assertEquals(0, model.observation?.leadMinutes)
        assertEquals("prediction", model.predictions.single().kind)
        assertEquals(5, model.predictions.single().leadMinutes)
        assertNull(model.model?.probabilityOrConfidence)
        assertEquals(0.0, model.model?.motion?.medianEastKmh!!, 0.0)
        assertEquals(69.5, model.model?.motion?.p95SpeedKmh!!, 0.0)
        assertEquals(false, model.model?.growthDecayOrNewCells)
        assertEquals(0.0, model.quality?.motionCappedVectorFraction!!, 0.0)
        assertEquals("In den nächsten 2 Stunden kein Regen erwartet", rainWindowMessage(model.rainEvent))

        val metadata = Gson().fromJson(
            """{"motion":{"capped_vector_fraction":0.0,"median_speed_kmh":0.4},"motion_units":"km/h"}""",
            NowcastMetadata::class.java,
        )
        assertEquals(0.4, metadata.motion?.medianSpeedKmh!!, 0.0)
        assertEquals("km/h", metadata.motionUnits)
    }

    @Test
    fun `forecast model preserves provider units metadata and missing values`() {
        val json = """
            {
              "provider":"Open-Meteo",
              "model_selection":"best_match",
              "model_note":"Model per time step is not exposed.",
              "probability_source":"Open-Meteo ensemble-derived precipitation probability",
              "timezone":"Europe/Berlin",
              "fetched_at_utc":"2026-10-18T10:00:00+00:00",
              "cache":{"status":"stale","data_age_seconds":901},
              "current":{"temperature_c":12.5,"apparent_temperature_c":11.0,"pressure_msl_hpa":1008.0},
              "hourly":[{"time_utc":"2026-10-18T10:00:00+00:00","temperature_c":12.5,"precipitation_probability_percent":null,"precipitation_mm":0.2}],
              "daily":[{"date_local":"2026-10-18","temperature_max_c":16.0,"temperature_min_c":8.0,"sunrise_utc":"2026-10-18T05:00:00+00:00"}]
            }
        """.trimIndent()
        val forecast = Gson().fromJson(json, WeatherForecastResponse::class.java)
        assertEquals("best_match", forecast.modelSelection)
        assertEquals("Europe/Berlin", forecast.timezone)
        assertEquals("stale", forecast.cache?.status)
        assertEquals(12.5, forecast.current?.temperatureC!!, 0.0)
        assertNull(forecast.hourly.single().precipitationProbabilityPercent)
        assertEquals(0.2, forecast.hourly.single().precipitationMm!!, 0.0)
        assertEquals("2026-10-18", forecast.daily.single().dateLocal)
        assertEquals("03:00", formatLocalTime("2026-03-29T01:00:00+00:00", ZoneId.of("Europe/Berlin")))
    }

    @Test
    fun `time labels use actual UTC timestamps`() {
        assertEquals("12:34", formatLocalTime("2026-10-18T12:34:00Z", ZoneId.of("UTC")))
        assertNull(formatLocalTime("not-a-timestamp", ZoneId.of("UTC")))
    }

    @Test
    fun `backend url rejects malformed and non-http schemes`() {
        assertFalse(runCatching { normalizeBackendUrl("ftp://weather.local") }.isSuccess)
        assertTrue(runCatching { normalizeBackendUrl("https://weather.local") }.isSuccess)
    }

    @Test
    fun `unreachable backend errors have a clear network message`() {
        assertTrue(java.net.UnknownHostException().toWeatherErrorMessage().contains("Netzwerk oder VPN"))
        assertTrue(java.net.SocketTimeoutException().toWeatherErrorMessage().contains("Zeitüberschreitung"))
        val parserError = IllegalStateException("Expected a string but was BEGIN_OBJECT at line 1 column 3411 path $.model.motion")
        assertEquals("Die Antwort des Backends hat ein unerwartetes Format.", parserError.toWeatherErrorMessage())
        assertFalse(parserError.toWeatherErrorMessage().contains("BEGIN_OBJECT"))
    }
}
