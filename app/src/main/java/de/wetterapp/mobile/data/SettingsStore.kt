package de.wetterapp.mobile.data

import android.content.Context

class SettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences("wetterapp_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        backendUrl = preferences.getString(KEY_BACKEND, null) ?: AppSettings().backendUrl,
        latitude = preferences.getString(KEY_LATITUDE, null)?.toDoubleOrNull(),
        longitude = preferences.getString(KEY_LONGITUDE, null)?.toDoubleOrNull(),
        radarOpacity = preferences.getFloat(KEY_OPACITY, AppSettings().radarOpacity).coerceIn(0.15f, 1f),
        themeMode = runCatching {
            ThemeMode.valueOf(preferences.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM),
        refreshIntervalMinutes = preferences.getInt(KEY_REFRESH, 5).coerceIn(1, 60),
        automaticLocationEnabled = preferences.getBoolean(KEY_AUTOMATIC_LOCATION, false),
    )

    fun save(settings: AppSettings) {
        preferences.edit().apply {
            putString(KEY_BACKEND, settings.backendUrl)
            if (settings.latitude == null) remove(KEY_LATITUDE) else putString(KEY_LATITUDE, settings.latitude.toString())
            if (settings.longitude == null) remove(KEY_LONGITUDE) else putString(KEY_LONGITUDE, settings.longitude.toString())
            putFloat(KEY_OPACITY, settings.radarOpacity.coerceIn(0.15f, 1f))
            putString(KEY_THEME, settings.themeMode.name)
            putInt(KEY_REFRESH, settings.refreshIntervalMinutes.coerceIn(1, 60))
            putBoolean(KEY_AUTOMATIC_LOCATION, settings.automaticLocationEnabled)
            apply()
        }
    }

    private companion object {
        const val KEY_BACKEND = "backend_url"
        const val KEY_LATITUDE = "latitude"
        const val KEY_LONGITUDE = "longitude"
        const val KEY_OPACITY = "radar_opacity"
        const val KEY_THEME = "theme_mode"
        const val KEY_REFRESH = "refresh_interval_minutes"
        const val KEY_AUTOMATIC_LOCATION = "automatic_location_enabled"
    }
}
