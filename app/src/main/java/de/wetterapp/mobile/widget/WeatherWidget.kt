package de.wetterapp.mobile.widget

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.wetterapp.mobile.MainActivity
import de.wetterapp.mobile.R
import de.wetterapp.mobile.data.SettingsStore
import java.util.Date
import kotlin.math.roundToInt

object WeatherWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(200.dp, 110.dp),
            DpSize(250.dp, 140.dp),
            DpSize(300.dp, 140.dp),
            DpSize(350.dp, 140.dp),
            DpSize(200.dp, 160.dp),
            DpSize(250.dp, 160.dp),
            DpSize(300.dp, 160.dp),
            DpSize(350.dp, 160.dp),
            DpSize(200.dp, 180.dp),
            DpSize(250.dp, 180.dp),
            DpSize(300.dp, 180.dp),
            DpSize(350.dp, 180.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = SettingsStore(context).load()
        val savedState = WeatherWidgetSnapshotStore.load(context)

        provideContent {
            val widgetSize = LocalSize.current
            val narrow = widgetSize.width < 240.dp
            val wideCompact = !narrow && widgetSize.height < 180.dp
            val compactVerticalBoost = if (narrow || wideCompact) {
                (widgetSize.height - 140.dp).coerceIn(0.dp, 16.dp)
            } else {
                0.dp
            }
            val latitude = settings.latitude
            val longitude = settings.longitude
            val hasLocation = latitude != null && latitude.isFinite() && latitude in -90.0..90.0 &&
                longitude != null && longitude.isFinite() && longitude in -180.0..180.0
            GlanceTheme(colors = widgetColors) {
                WeatherWidgetContent(
                    context = context,
                    state = savedState,
                    hasLocation = hasLocation,
                    compact = narrow || wideCompact,
                    narrow = narrow,
                    wideCompact = wideCompact,
                    widgetWidth = widgetSize.width,
                    compactVerticalBoost = compactVerticalBoost,
                )
            }
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WeatherWidgetContent(
    context: Context,
    state: WeatherWidgetSavedState,
    hasLocation: Boolean,
    compact: Boolean,
    narrow: Boolean,
    wideCompact: Boolean,
    widgetWidth: Dp,
    compactVerticalBoost: Dp,
) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color.Black))
            .padding(horizontal = 8.dp, vertical = if (compact) 0.dp else 9.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.Top,
        horizontalAlignment = Alignment.Horizontal.Start,
    ) {
        if (!hasLocation) {
            Text(
                text = context.getString(R.string.widget_no_location_title),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = context.getString(R.string.widget_no_location_message),
                style = bodyStyle(GlanceTheme.colors.onSurfaceVariant),
            )
            Spacer(GlanceModifier.defaultWeight())
            WidgetAccent()
            return@Column
        }

        val snapshot = state.snapshot
        if (snapshot == null) {
            Text(
                text = context.getString(R.string.widget_title),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = context.getString(
                    if (state.refreshPending) R.string.widget_loading
                    else R.string.widget_unavailable,
                ),
                style = bodyStyle(GlanceTheme.colors.onSurfaceVariant),
            )
            Spacer(GlanceModifier.defaultWeight())
            WidgetAccent()
            return@Column
        }

        WeatherWidgetHeader(context, snapshot, state.refreshPending, compact, compactVerticalBoost)
        WeatherWidgetCurrent(context, snapshot, compact, narrow, wideCompact, compactVerticalBoost)
        WidgetDivider()
        val forecastDays = snapshot.forecastDays.orEmpty()
        if (forecastDays.isNotEmpty()) {
            val weeklyDaysModifier = if (compact && !narrow) {
                GlanceModifier.fillMaxWidth().defaultWeight()
            } else {
                GlanceModifier.fillMaxWidth().height(
                    if (compact) 66.dp + compactVerticalBoost * 0.75f else 80.dp,
                )
            }
            WeeklyWeatherDays(context, forecastDays, widgetWidth, compact, compactVerticalBoost, weeklyDaysModifier)
        } else {
            CompactWeatherDays(context, snapshot.nextDays, narrow)
        }
        WidgetAccent(compact)
        Spacer(GlanceModifier.height(if (compact) 1.dp else 3.dp))
        Text(
            text = context.getString(R.string.widget_attribution),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = if (wideCompact) 7.sp else 8.sp),
            maxLines = 1,
        )
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WeatherWidgetHeader(
    context: Context,
    snapshot: WeatherWidgetSnapshot,
    refreshPending: Boolean,
    compact: Boolean,
    compactVerticalBoost: Dp,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(if (compact) 18.dp + compactVerticalBoost * 0.08f else 24.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = "⚙",
            modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>()),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 17.sp),
        )
        Spacer(GlanceModifier.width(6.dp))
        Text(
            text = context.getString(R.string.widget_location_title),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = if (compact) 14.sp else 13.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        val dataStale = snapshot.providerDataStale ||
            System.currentTimeMillis() - snapshot.updatedAtMillis > MAX_FRESH_AGE_MILLIS
        val stale = dataStale || refreshPending
        val updatedAt = DateFormat.getTimeFormat(context).format(Date(snapshot.updatedAtMillis))
        if (compact) {
            Text(
                text = DateFormat.format("EEEE, MMM d", Date()).toString(),
                modifier = GlanceModifier.clickable(actionRunCallback<WeatherWidgetRefreshAction>()),
                style = TextStyle(
                    color = if (dataStale) GlanceTheme.colors.error else GlanceTheme.colors.onSurface,
                    fontSize = 10.sp,
                ),
                maxLines = 1,
            )
        } else {
            Column(
                modifier = GlanceModifier.clickable(actionRunCallback<WeatherWidgetRefreshAction>()),
                horizontalAlignment = Alignment.Horizontal.End,
            ) {
                Text(
                    text = DateFormat.format("EEE, d. MMM", Date()).toString(),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 10.sp),
                    maxLines = 1,
                )
                Text(
                    text = context.getString(
                        if (stale) R.string.widget_updated_stale else R.string.widget_updated,
                        updatedAt,
                    ),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 8.sp),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.width(5.dp))
        Text(
            text = "↻",
            modifier = GlanceModifier.clickable(actionRunCallback<WeatherWidgetRefreshAction>()),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = if (compact) 18.sp else 20.sp),
        )
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WeatherWidgetCurrent(
    context: Context,
    snapshot: WeatherWidgetSnapshot,
    compact: Boolean,
    narrow: Boolean,
    wideCompact: Boolean,
    compactVerticalBoost: Dp,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(if (compact) 42.dp + compactVerticalBoost * 0.18f else 48.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = formatWidgetTemperature(snapshot.currentTemperatureC, includeUnit = true),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = if (narrow) 28.sp else if (wideCompact) 30.sp else if (compact) 32.sp else 38.sp,
                fontWeight = FontWeight.Normal,
            ),
            maxLines = 1,
        )
        val kind = weatherWidgetKind(snapshot.currentWeatherCode)
        if (kind != null) {
            Image(
                provider = ImageProvider(weatherIcon(kind)),
                contentDescription = conditionLabel(context, snapshot.currentWeatherCode),
                modifier = GlanceModifier.size(if (compact) 40.dp + compactVerticalBoost * 0.25f else 45.dp),
            )
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.clickable(actionRunCallback<WeatherWidgetRefreshAction>()),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = "☂ ${formatWidgetProbability(snapshot.precipitationProbabilityPercent)}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = if (narrow || wideCompact) 10.sp else 12.sp,
                ),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(
                text = widgetWindArrow(snapshot.windDirectionDegrees),
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp),
            )
            Spacer(GlanceModifier.width(3.dp))
            Text(
                text = (snapshot.windSpeedKmh?.roundToInt()?.toString() ?: "–") + " km/h",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = if (narrow || wideCompact) 10.sp else 12.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WeeklyWeatherDays(
    context: Context,
    days: List<WeatherWidgetDay>,
    widgetWidth: Dp,
    compact: Boolean,
    compactVerticalBoost: Dp,
    rowModifier: GlanceModifier,
) {
    if (days.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_forecast_unavailable),
            style = bodyStyle(GlanceTheme.colors.onSurfaceVariant),
        )
        return
    }

    val visibleDays = days.take(7)
    val dayCellWidth = (widgetWidth - 16.dp) / visibleDays.size
    val iconSize = if (compact) {
        ((dayCellWidth * 0.9f).coerceIn(28.dp, 36.dp) + compactVerticalBoost * 0.3f).coerceAtMost(42.dp)
    } else {
        (dayCellWidth * 1.1f).coerceIn(34.dp, 48.dp)
    }
    val forecastFontSize = when {
        dayCellWidth >= 44.dp -> 13.sp
        dayCellWidth >= 38.dp -> 12.sp
        dayCellWidth >= 32.dp -> 11.sp
        else -> 10.sp
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        visibleDays.forEach { day ->
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = formatWidgetDayLabel(day.dateLocal),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = forecastFontSize),
                    maxLines = 1,
                )
                val kind = weatherWidgetKind(day.weatherCode)
                if (kind != null) {
                    Image(
                        provider = ImageProvider(weatherIcon(kind)),
                        contentDescription = conditionLabel(context, day.weatherCode),
                        modifier = GlanceModifier.size(iconSize),
                    )
                } else {
                    Spacer(GlanceModifier.size(iconSize))
                }
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text(
                        text = formatWidgetTemperature(day.highC),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = forecastFontSize,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "/" + formatWidgetTemperature(day.lowC),
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = forecastFontSize),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun CompactWeatherDays(context: Context, days: List<WeatherWidgetDay>, narrow: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        days.take(3).forEach { day ->
            Column(
                modifier = GlanceModifier.width(if (narrow) 60.dp else 70.dp),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = formatWidgetDayLabel(day.dateLocal),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                    maxLines = 1,
                )
                val kind = weatherWidgetKind(day.weatherCode)
                if (kind != null) {
                    Image(
                        provider = ImageProvider(weatherIcon(kind)),
                        contentDescription = conditionLabel(context, day.weatherCode),
                    modifier = GlanceModifier.size(30.dp),
                    )
                }
                Text(
                    text = formatWidgetTemperature(day.highC) + " / " + formatWidgetTemperature(day.lowC),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }
        if (days.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_days_unavailable),
                style = bodyStyle(GlanceTheme.colors.onSurfaceVariant),
            )
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WidgetDivider() {
    Spacer(
        GlanceModifier.fillMaxWidth().height(1.dp)
            .background(ColorProvider(Color(0xFF4A4A4A))),
    )
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WidgetAccent(compact: Boolean = false) {
    Spacer(
        GlanceModifier.fillMaxWidth().height(if (compact) 4.dp else 5.dp)
            .background(ColorProvider(Color(0xFFB5D83A))),
    )
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun bodyStyle(color: ColorProvider) = TextStyle(
    color = color,
    fontSize = 12.sp,
)

private fun formatWidgetDayLabel(dateLocal: String): String =
    runCatching {
        java.time.LocalDate.parse(dateLocal)
            .format(java.time.format.DateTimeFormatter.ofPattern("EEE", java.util.Locale.getDefault()))
            .replaceFirstChar(Char::uppercase)
            .removeSuffix(".")
    }.getOrDefault("–")

private fun conditionLabel(context: Context, code: Int?): String = context.getString(
    when (weatherWidgetKind(code)) {
        WeatherWidgetWeatherKind.CLEAR -> R.string.widget_condition_sunny
        WeatherWidgetWeatherKind.PARTLY_CLOUDY -> R.string.widget_condition_partly_cloudy
        WeatherWidgetWeatherKind.CLOUDY -> R.string.widget_condition_cloudy
        WeatherWidgetWeatherKind.FOG -> R.string.widget_condition_fog
        WeatherWidgetWeatherKind.DRIZZLE -> R.string.widget_condition_drizzle
        WeatherWidgetWeatherKind.FREEZING_DRIZZLE -> R.string.widget_condition_freezing_drizzle
        WeatherWidgetWeatherKind.RAIN -> R.string.widget_condition_rain
        WeatherWidgetWeatherKind.FREEZING_RAIN -> R.string.widget_condition_freezing_rain
        WeatherWidgetWeatherKind.SNOW -> R.string.widget_condition_snow
        WeatherWidgetWeatherKind.THUNDERSTORM -> R.string.widget_condition_thunderstorm
        null -> R.string.widget_condition_unknown
    },
)

private fun weatherIcon(kind: WeatherWidgetWeatherKind): Int = when (kind) {
    WeatherWidgetWeatherKind.CLEAR -> R.drawable.widget_weather_sunny
    WeatherWidgetWeatherKind.PARTLY_CLOUDY -> R.drawable.widget_weather_partly_cloudy
    WeatherWidgetWeatherKind.CLOUDY -> R.drawable.widget_weather_cloudy
    WeatherWidgetWeatherKind.FOG -> R.drawable.widget_weather_fog
    WeatherWidgetWeatherKind.DRIZZLE,
    WeatherWidgetWeatherKind.FREEZING_DRIZZLE,
    WeatherWidgetWeatherKind.RAIN,
    WeatherWidgetWeatherKind.FREEZING_RAIN -> R.drawable.widget_weather_rain
    WeatherWidgetWeatherKind.SNOW -> R.drawable.widget_weather_snow
    WeatherWidgetWeatherKind.THUNDERSTORM -> R.drawable.widget_weather_thunderstorm
}

private val widgetColors = ColorProviders(
    light = lightColorScheme(
        primary = Color(0xFF7D98F4),
        background = Color.Black,
        surface = Color.Black,
        onSurface = Color.White,
        onSurfaceVariant = Color(0xFFB8B8B8),
    ),
    dark = darkColorScheme(
        primary = Color(0xFF7D98F4),
        background = Color.Black,
        surface = Color.Black,
        onSurface = Color.White,
        onSurfaceVariant = Color(0xFFB8B8B8),
    ),
)

private const val MAX_FRESH_AGE_MILLIS = 90 * 60 * 1000L
