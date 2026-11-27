package de.wetterapp.mobile.widget

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.wetterapp.mobile.data.SettingsStore
import de.wetterapp.mobile.data.WeatherApiFactory
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

object WeatherWidgetScheduler {
    private const val PERIODIC_WORK = "weather-widget-hourly-refresh"
    private const val ONE_TIME_WORK = "weather-widget-refresh-now"

    /**
     * Schedule a deduplicated immediate refresh after the saved location or backend changes.
     * The network request always reads the latest SettingsStore values inside the worker.
     */
    fun refreshNow(context: Context) {
        val appContext = context.applicationContext
        val request = OneTimeWorkRequestBuilder<WeatherWidgetRefreshWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, RETRY_BACKOFF_MINUTES, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            ONE_TIME_WORK,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    internal fun ensureHourlyRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<WeatherWidgetRefreshWorker>(
            REFRESH_INTERVAL_HOURS,
            TimeUnit.HOURS,
            REFRESH_FLEX_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints())
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    internal fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).apply {
            cancelUniqueWork(PERIODIC_WORK)
            cancelUniqueWork(ONE_TIME_WORK)
        }
    }

    private fun networkConstraints() = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    private const val REFRESH_INTERVAL_HOURS = 1L
    private const val REFRESH_FLEX_INTERVAL_MINUTES = 15L
    private const val RETRY_BACKOFF_MINUTES = 15L
}

class WeatherWidgetRefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WeatherWidgetScheduler.refreshNow(context)
    }
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WeatherWidget

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WeatherWidgetScheduler.ensureHourlyRefresh(context)
        WeatherWidgetScheduler.refreshNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WeatherWidgetScheduler.refreshNow(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WeatherWidgetScheduler.cancel(context)
    }
}

class WeatherWidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val widgetIds = android.appwidget.AppWidgetManager.getInstance(applicationContext)
            .getAppWidgetIds(ComponentName(applicationContext, WeatherWidgetReceiver::class.java))
        if (widgetIds.isEmpty()) return Result.success()

        WeatherWidgetSnapshotStore.markRefreshPending(applicationContext)
        WeatherWidget.updateAll(applicationContext)

        val settings = SettingsStore(applicationContext).load()
        val latitude = settings.latitude?.takeIf { it.isFinite() && it in -90.0..90.0 }
        val longitude = settings.longitude?.takeIf { it.isFinite() && it in -180.0..180.0 }
        if (latitude == null || longitude == null) {
            WeatherWidget.updateAll(applicationContext)
            return Result.success()
        }

        return try {
            val response = WeatherApiFactory.create(settings.backendUrl).weatherForecast(latitude, longitude)
            val snapshot = WeatherWidgetForecastMapper.map(response, System.currentTimeMillis())
                ?: throw IllegalStateException("Forecast response contained no display data")
            if (snapshot.providerDataStale) {
                // Do not replace the last successful widget data with a stale cache response.
                // Treat it as a failed refresh so WorkManager retries automatically with backoff.
                WeatherWidgetSnapshotStore.markRefreshFailed(applicationContext)
                Log.w(LOG_TAG, "Backend returned stale forecast data; keeping the previous widget snapshot and retrying")
                WeatherWidget.updateAll(applicationContext)
                return Result.retry()
            }
            WeatherWidgetSnapshotStore.save(applicationContext, snapshot)
            WeatherWidget.updateAll(applicationContext)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            WeatherWidgetSnapshotStore.markRefreshFailed(applicationContext)
            Log.w(LOG_TAG, "Weather widget refresh failed")
            WeatherWidget.updateAll(applicationContext)
            Result.retry()
        }
    }

    private companion object {
        const val LOG_TAG = "WeatherWidget"
    }
}
