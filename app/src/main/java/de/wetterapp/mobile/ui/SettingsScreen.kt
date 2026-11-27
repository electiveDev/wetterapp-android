package de.wetterapp.mobile.ui

import de.wetterapp.mobile.toWeatherErrorMessage
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.wetterapp.mobile.AppUiState
import de.wetterapp.mobile.data.AppSettings
import de.wetterapp.mobile.data.DeviceLocationProvider
import de.wetterapp.mobile.data.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: AppUiState,
    updateSettings: (AppSettings) -> Unit,
    updateLocation: (Double, Double) -> Unit,
    testBackend: (String) -> Unit,
    setTheme: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var backendUrl by rememberSaveable(state.settings.backendUrl) { mutableStateOf(state.settings.backendUrl) }
    var latitude by rememberSaveable(state.settings.latitude) { mutableStateOf(state.settings.latitude?.toString().orEmpty()) }
    var longitude by rememberSaveable(state.settings.longitude) { mutableStateOf(state.settings.longitude?.toString().orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var automaticLocationPermissionRequest by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val saveDeviceLocation: (Boolean) -> Unit = { enableAutomaticLocation ->
        val updatedSettings = state.settings.copy(
            automaticLocationEnabled = state.settings.automaticLocationEnabled || enableAutomaticLocation,
        )
        if (enableAutomaticLocation) updateSettings(updatedSettings)
        coroutineScope.launch {
            val location = DeviceLocationProvider.currentOrRecent(context)
            if (location == null) {
                validationError = "Kein aktueller Standort verfügbar. Bitte Standortdienste aktivieren und erneut versuchen."
            } else {
                latitude = location.latitude.toString()
                longitude = location.longitude.toString()
                updateLocation(location.latitude, location.longitude)
                validationError = null
            }
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val enableAutomaticLocation = automaticLocationPermissionRequest
        automaticLocationPermissionRequest = false
        if (permissions.values.any { it }) saveDeviceLocation(enableAutomaticLocation)
        else validationError = "Standortzugriff wurde nicht erlaubt."
    }
    val requestDeviceLocation: (Boolean) -> Unit = { enableAutomaticLocation ->
        if (DeviceLocationProvider.hasForegroundPermission(context)) {
            saveDeviceLocation(enableAutomaticLocation)
        } else {
            automaticLocationPermissionRequest = enableAutomaticLocation
            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Backend", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Backend-Adresse") },
                    supportingText = { Text("Standard: http://192.168.2.127:8000 · LAN/VPN erforderlich") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        val latText = latitude.trim()
                        val lonText = longitude.trim()
                        val hasNoLocation = latText.isEmpty() && lonText.isEmpty()
                        val lat = if (hasNoLocation) null else latText.replace(',', '.').toDoubleOrNull()
                        val lon = if (hasNoLocation) null else lonText.replace(',', '.').toDoubleOrNull()
                        val validUrl = runCatching { de.wetterapp.mobile.data.normalizeBackendUrl(backendUrl) }.getOrNull()
                        if (validUrl == null) validationError = "Bitte eine gültige HTTP(S)-Backend-Adresse ohne Zugangsdaten eingeben."
                        else if (!hasNoLocation && (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0)) validationError = "Bitte beide gültigen Koordinaten eingeben oder beide Felder leeren."
                        else {
                            validationError = null
                            val saved = state.settings.copy(backendUrl = validUrl.trimEnd('/'), latitude = lat, longitude = lon)
                            updateSettings(saved)
                            backendUrl = saved.backendUrl
                        }
                    }) { Text("Speichern") }
                    Button(onClick = { testBackend(backendUrl) }) { Text("Verbindung testen") }
                }
                validationError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                state.healthResult?.let { result ->
                    Text(
                        result.fold(
                            onSuccess = { health -> "Verbunden · ${health.status ?: "Status unbekannt"} · Version ${health.version ?: "unbekannt"}" },
                            onFailure = { "Verbindung fehlgeschlagen: ${it.toWeatherErrorMessage()}" },
                        ),
                        color = if (result.isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        Card(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Standort", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Breitengrad") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("Längengrad") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                }
                Text("Ohne ausgewählten Standort wird keine Punktprognose abgefragt. Tippe alternativ einen Punkt auf der Radarkarte an.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Automatischen Standort verwenden", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Beim Öffnen oder Zurückkehren, höchstens alle 10 Minuten.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.settings.automaticLocationEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) requestDeviceLocation(true)
                            else updateSettings(state.settings.copy(automaticLocationEnabled = false))
                        },
                    )
                }
                Button(onClick = { requestDeviceLocation(false) }) { Text("Standort jetzt aktualisieren") }
                Text(
                    "Standort wird nur bei geöffneter App erfasst. Das Widget lädt Wetterdaten im Hintergrund etwa stündlich bei Netzwerkverbindung.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Darstellung", style = MaterialTheme.typography.titleMedium)
                Text("Design", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(selected = state.settings.themeMode == mode, onClick = { setTheme(mode) }, label = { Text(mode.label()) })
                    }
                }
                Text("Regenradar-Deckkraft · ${(state.settings.radarOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = state.settings.radarOpacity,
                    onValueChange = { updateSettings(state.settings.copy(radarOpacity = it)) },
                    valueRange = 0.15f..1f,
                )
                Text("Aktualisierung im Vordergrund", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 5, 10, 15).forEach { minutes ->
                        FilterChip(
                            selected = state.settings.refreshIntervalMinutes == minutes,
                            onClick = { updateSettings(state.settings.copy(refreshIntervalMinutes = minutes)) },
                            label = { Text("$minutes min") },
                        )
                    }
                }
                Text(
                    "Die App aktualisiert Wetterdaten, solange sie geöffnet ist. Das Widget aktualisiert sich unabhängig davon ungefähr stündlich.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Temperatureinheit: Celsius", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Text(
                "Datenquelle: Deutscher Wetterdienst (DWD), RADOLAN, CC BY 4.0. Basiskarte: OpenFreeMap / OpenStreetMap-Mitwirkende.",
                Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Hell"
    ThemeMode.DARK -> "Dunkel"
}
