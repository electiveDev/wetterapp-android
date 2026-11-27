package de.wetterapp.mobile

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import org.maplibre.android.MapLibre
import de.wetterapp.mobile.widget.WeatherWidgetReceiver
import de.wetterapp.mobile.widget.WeatherWidgetScheduler

class WetterappApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)

        val widgetIds = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, WeatherWidgetReceiver::class.java))
        if (widgetIds.isNotEmpty()) {
            WeatherWidgetScheduler.ensureHourlyRefresh(this)
            WeatherWidgetScheduler.refreshNow(this)
        }
    }
}
