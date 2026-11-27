package de.wetterapp.mobile.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.wetterapp.mobile.AppUiState
import de.wetterapp.mobile.WeatherViewModel
import kotlinx.coroutines.delay

private enum class AppScreen(val title: String) {
    HOME("Heute"), FORECAST("Vorhersage"), RADAR("Regen"), SETTINGS("Einstellungen")
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WetterApp(model: WeatherViewModel, state: AppUiState) {
    var screenName by rememberSaveable { mutableStateOf(AppScreen.HOME.name) }
    val screen = AppScreen.valueOf(screenName)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    DisposableEffect(lifecycleOwner, model, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) model.refreshAutomaticLocation(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            model.refreshAutomaticLocation(context)
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(lifecycleOwner, state.settings.refreshIntervalMinutes) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(state.settings.refreshIntervalMinutes * 60_000L)
                model.refresh()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screen.title) },
                actions = {
                    IconButton(onClick = model::refresh, enabled = !state.refreshing) {
                        Icon(Icons.Default.Refresh, contentDescription = "Daten aktualisieren")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = screen == AppScreen.HOME,
                    onClick = { screenName = AppScreen.HOME.name },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Heute") },
                )
                NavigationBarItem(
                    selected = screen == AppScreen.RADAR,
                    onClick = { screenName = AppScreen.RADAR.name },
                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                    label = { Text("Regen") },
                )
                NavigationBarItem(
                    selected = screen == AppScreen.FORECAST,
                    onClick = { screenName = AppScreen.FORECAST.name },
                    icon = { Icon(Icons.Default.Cloud, contentDescription = null) },
                    label = { Text("Vorhersage") },
                )
                NavigationBarItem(
                    selected = screen == AppScreen.SETTINGS,
                    onClick = { screenName = AppScreen.SETTINGS.name },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Einstellungen") },
                )
            }
        },
    ) { padding ->
        when (screen) {
            AppScreen.HOME -> HomeScreen(
                state,
                onOpenRadar = { screenName = AppScreen.RADAR.name },
                onOpenForecast = { screenName = AppScreen.FORECAST.name },
                modifier = Modifier.padding(padding),
            )
            AppScreen.FORECAST -> ForecastScreen(state, modifier = Modifier.padding(padding))
            AppScreen.RADAR -> RadarScreen(state, model::selectRadarFrame, model::selectNowcastFrame, model::updateSettings, modifier = Modifier.padding(padding))
            AppScreen.SETTINGS -> SettingsScreen(
                state,
                model::updateSettings,
                model::updateLocation,
                model::testBackend,
                model::setTheme,
                modifier = Modifier.padding(padding),
            )
        }
    }
}
