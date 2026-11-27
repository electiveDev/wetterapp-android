package de.wetterapp.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.wetterapp.mobile.AppUiState
import de.wetterapp.mobile.data.PrecipitationSample
import de.wetterapp.mobile.data.formatLocalDateTime
import de.wetterapp.mobile.data.rainWindowMessage
import java.util.Locale

@Composable
fun HomeScreen(
    state: AppUiState,
    onOpenRadar: () -> Unit,
    onOpenForecast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasLocation = state.settings.latitude != null && state.settings.longitude != null
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Regenprognose", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = when {
                        !hasLocation -> "Standort auswählen"
                        state.point?.rainEvent?.status != null -> state.point.rainEvent.status.toGermanRainStatus()
                        state.refreshing -> "Wetter wird geladen"
                        state.nowcastError != null -> "Regenprognose nicht verfügbar"
                        else -> "Regenprognose wird geladen"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (hasLocation) {
                    Text(
                        "Für deinen Standort",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.point?.observation?.precipitationRateMmH?.let { rate ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        androidx.compose.material3.Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("${rate.oneDecimal()} mm/h aktuell", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (state.refreshing && state.point == null) CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }

        ForecastSummaryCard(state, onOpenForecast)

        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Regen in den nächsten 2 Stunden", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                val samples = buildList {
                    state.point?.observation?.let(::add)
                    addAll(state.point?.predictions.orEmpty())
                }.sortedBy(PrecipitationSample::leadMinutes)
                if (samples.isNotEmpty() && samples.any { it.precipitationRateMmH != null }) {
                    PrecipitationChart(samples)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Gemessen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Vorhersage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("Jetzt", "30 Min", "1 Std", "1½ Std", "2 Std").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    Text(
                        rainWindowMessage(state.point?.rainEvent),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text("Regenverlauf ist noch nicht verfügbar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.point?.quality?.uncertainty.equals("high", ignoreCase = true)) {
                    Text("Die Regenentwicklung ist unsicher.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.point?.dataAgeSeconds?.let { age ->
                    val generated = state.point.generatedAtUtc?.let(::formatLocalDateTime)
                    val stale = age > 900 || state.point.quality?.status in listOf("stale", "outdated")
                    Text(
                        (if (stale) "Daten veraltet · " else "") + if (generated != null) "Stand $generated" else "Aktualisiert vor ${age / 60} Min.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(onClick = onOpenRadar, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(18.dp)) {
            Text(if (hasLocation) "Regen ansehen" else "Standort auswählen", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PrecipitationChart(samples: List<PrecipitationSample>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val forecastColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val valid = samples.filter { it.precipitationRateMmH != null && it.leadMinutes in 0..120 }
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val left = 5.dp.toPx()
        val right = size.width - 5.dp.toPx()
        val top = 9.dp.toPx()
        val bottom = size.height - 12.dp.toPx()
        val maxRate = (valid.maxOfOrNull { it.precipitationRateMmH ?: 0.0 } ?: 0.0).coerceAtLeast(1.0)
        for (fraction in 0..3) {
            val y = top + (bottom - top) * fraction / 3f
            drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
        }
        if (valid.size < 2) return@Canvas
        val points = valid.map { sample ->
            val x = left + (right - left) * (sample.leadMinutes.coerceIn(0, 120) / 120f)
            val rate = sample.precipitationRateMmH ?: 0.0
            val y = bottom - (bottom - top) * (rate / maxRate).toFloat().coerceIn(0f, 1f)
            Offset(x, y)
        }
        val observationCount = valid.count { it.kind.equals("observation", true) }
        val observed = points.take(observationCount.coerceAtLeast(1))
        val predicted = points.drop((observationCount - 1).coerceAtLeast(0))
        fun pathFor(data: List<Offset>) = Path().apply {
            data.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
        }
        if (observed.size >= 2) drawPath(pathFor(observed), lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        if (predicted.size >= 2) drawPath(pathFor(predicted), forecastColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        points.forEachIndexed { index, point ->
            drawCircle(if (index < observationCount) lineColor else forecastColor, radius = 3.5.dp.toPx(), center = point)
        }
    }
}

private fun String?.toGermanRainStatus(): String = when (this?.lowercase(Locale.ROOT)) {
    "no_rain_expected" -> "Kein Regen erwartet"
    "rain_expected", "rain" -> "Regen erwartet"
    "rain_now", "raining" -> "Es regnet gerade"
    "uncertain" -> "Regenentwicklung unsicher"
    null, "" -> "Regenprognose noch nicht verfügbar"
    else -> replace('_', ' ').replaceFirstChar { it.uppercase(Locale.GERMANY) }
}

private fun Double.oneDecimal(): String = String.format(Locale.GERMANY, "%.1f", this)
