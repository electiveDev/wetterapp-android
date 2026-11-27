package de.wetterapp.mobile.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.wetterapp.mobile.AppUiState
import de.wetterapp.mobile.data.CurrentWeather
import de.wetterapp.mobile.data.DailyWeather
import de.wetterapp.mobile.data.HourlyWeather
import de.wetterapp.mobile.data.WeatherForecastResponse
import de.wetterapp.mobile.data.formatLocalDateTime
import de.wetterapp.mobile.data.formatLocalTime
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ForecastSummaryCard(state: AppUiState, onOpenForecast: () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Wetter heute", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            val forecast = state.weatherForecast
            when {
                state.settings.latitude == null -> Text("Standort auswählen.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                forecast?.current != null -> {
                    CurrentConditions(forecast.current)
                    forecast.hourly.take(5).takeIf { it.isNotEmpty() }?.let { hours ->
                        Text("Nächste Stunden", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        HourlyPreview(hours, forecast)
                    }
                    forecast.daily.take(3).takeIf { it.isNotEmpty() }?.let { days ->
                        Text("Nächste Tage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        days.forEach { DailyPreview(it, forecast) }
                    }
                    ForecastProvenance(forecast, state.weatherError)
                }
                state.refreshing -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                state.weatherError != null -> Text("Vorhersage momentan nicht verfügbar.", color = MaterialTheme.colorScheme.error)
                else -> Text("Vorhersage noch nicht verfügbar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpenForecast, modifier = Modifier.fillMaxWidth()) {
                Text("Mehr Vorhersage")
            }
        }
    }
}

@Composable
fun ForecastScreen(state: AppUiState, modifier: Modifier = Modifier) {
    var selectedPeriod by rememberSaveable { mutableStateOf("hourly") }
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val forecast = state.weatherForecast
        when {
            state.settings.latitude == null -> ForecastMessage("Standort auswählen.")
            forecast?.current != null -> {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Aktuell", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        CurrentConditions(forecast.current)
                        ForecastProvenance(forecast, state.weatherError)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedPeriod == "hourly", onClick = { selectedPeriod = "hourly" }, label = { Text("Stunden") })
                    FilterChip(selected = selectedPeriod == "daily", onClick = { selectedPeriod = "daily" }, label = { Text("Tage") })
                }
                if (selectedPeriod == "hourly") {
                    forecast.hourly.take(48).forEach { HourlyRow(it, forecast) }
                } else {
                    forecast.daily.forEach { DailyRow(it, forecast) }
                }
            }
            state.refreshing -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
            state.weatherError != null -> ForecastMessage("Vorhersage momentan nicht verfügbar.", error = true)
            else -> ForecastMessage("Vorhersage noch nicht verfügbar.")
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun CurrentConditions(current: CurrentWeather) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(current.temperatureC.temperatureLabel(), fontSize = 42.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(current.weatherCode.toWeatherLabel(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Gefühlt ${current.apparentTemperatureC.temperatureLabel()}", style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Metric("Wind", current.windSpeedKmh.speedLabel(), Modifier.weight(1f))
        Metric("Regen", current.precipitationMm.amountLabel(), Modifier.weight(1f))
        Metric("Luftfeuchte", current.relativeHumidityPercent.percentLabel(), Modifier.weight(1f))
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HourlyPreview(hours: List<HourlyWeather>, forecast: WeatherForecastResponse) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        hours.forEach { hour ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(hour.timeUtc?.let { formatLocalTime(it, forecastZone(forecast)) } ?: "—", style = MaterialTheme.typography.labelMedium)
                    Text(hour.weatherCode.toWeatherSymbol(), fontSize = 20.sp)
                    Text(hour.temperatureC.temperatureLabel(), fontWeight = FontWeight.SemiBold)
                    Text(hour.precipitationProbabilityPercent.probabilityLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun DailyPreview(day: DailyWeather, forecast: WeatherForecastResponse) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(day.dateLocal.formatDayLabel(forecast), modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium)
        Text(day.weatherCode.toWeatherSymbol(), modifier = Modifier.weight(0.35f))
        Text("${day.temperatureMinC.temperatureLabel()} / ${day.temperatureMaxC.temperatureLabel()}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(day.precipitationProbabilityMaxPercent.probabilityLabel(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun HourlyRow(hour: HourlyWeather, forecast: WeatherForecastResponse) {
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(0.95f)) {
                Text(hour.timeUtc?.let { formatLocalDateTime(it, forecastZone(forecast)) } ?: "Uhrzeit nicht verfügbar", fontWeight = FontWeight.SemiBold)
                Text(hour.weatherCode.toWeatherLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(hour.weatherCode.toWeatherSymbol(), fontSize = 21.sp)
            Column(Modifier.weight(0.8f)) {
                Text(hour.temperatureC.temperatureLabel(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${hour.precipitationMm.amountLabel()} Regen", style = MaterialTheme.typography.labelSmall)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(hour.precipitationProbabilityPercent.probabilityLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun DailyRow(day: DailyWeather, forecast: WeatherForecastResponse) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(day.dateLocal.formatDayLabel(forecast), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(day.weatherCode.toWeatherLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(day.weatherCode.toWeatherSymbol(), fontSize = 25.sp)
                Text("${day.temperatureMinC.temperatureLabel()} / ${day.temperatureMaxC.temperatureLabel()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            }
            Text("Regen ${day.precipitationSumMm.amountLabel()} · Chance ${day.precipitationProbabilityMaxPercent.probabilityLabel()}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ForecastProvenance(forecast: WeatherForecastResponse, error: String?) {
    val age = forecast.cache?.dataAgeSeconds
    val stale = forecast.cache?.status == "stale"
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            buildString {
                append(forecast.provider ?: "Wetterdaten")
                append(" · automatisch ausgewählt")
                if (stale) append(" · Daten veraltet")
                age?.let { append(" · Stand vor ${it / 60} Min.") }
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (stale || error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (error != null) Text("Aktualisierung derzeit nicht möglich", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        Text(forecast.attribution ?: "Weather data by Open-Meteo.com, CC BY 4.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ForecastMessage(text: String, error: Boolean = false) {
    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text,
            Modifier.padding(20.dp),
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun forecastZone(forecast: WeatherForecastResponse): ZoneId =
    forecast.timezone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()

private fun Double?.temperatureLabel(): String = this?.let { "${it.roundToInt()} °C" } ?: "—"
private fun Double?.speedLabel(): String = this?.let { "${it.roundToInt()} km/h" } ?: "—"
private fun Double?.amountLabel(): String = this?.let { String.format(Locale.GERMANY, "%.1f mm", it) } ?: "—"
private fun Double?.percentLabel(): String = this?.let { "${it.roundToInt()} %" } ?: "—"
private fun Double?.probabilityLabel(): String = this?.let { "${it.roundToInt()} %" } ?: "—"

private fun String?.formatDayLabel(forecast: WeatherForecastResponse): String = this?.let {
    runCatching {
        val date = LocalDate.parse(it)
        val today = LocalDate.now(forecastZone(forecast))
        when (date) {
            today -> "Heute"
            today.plusDays(1) -> "Morgen"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d. MMM", Locale.GERMANY))
        }
    }.getOrNull()
} ?: "Tag nicht verfügbar"

private fun Int?.toWeatherLabel(): String = when (this) {
    0 -> "Klar"
    1 -> "Überwiegend klar"
    2 -> "Teilweise bewölkt"
    3 -> "Bedeckt"
    45, 48 -> "Nebel"
    51 -> "Leichter Nieselregen"
    53 -> "Mäßiger Nieselregen"
    55, 56, 57 -> "Dichter oder gefrierender Nieselregen"
    61 -> "Leichter Regen"
    63 -> "Mäßiger Regen"
    65, 66, 67 -> "Starker oder gefrierender Regen"
    71, 73, 75, 77 -> "Schnee"
    80 -> "Leichte Regenschauer"
    81 -> "Regenschauer"
    82 -> "Starke Regenschauer"
    85, 86 -> "Schneeschauer"
    95, 96, 97, 99 -> "Gewitter"
    null -> "Wetterlage nicht verfügbar"
    else -> "Wetterlage unbekannt"
}

private fun Int?.toWeatherSymbol(): String = when (this) {
    0, 1 -> "☀"
    2 -> "⛅"
    3, 45, 48 -> "☁"
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "🌧"
    71, 73, 75, 77, 85, 86 -> "❄"
    95, 96, 97, 99 -> "⛈"
    else -> "·"
}
