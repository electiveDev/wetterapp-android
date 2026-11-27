package de.wetterapp.mobile.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

object DeviceLocationProvider {
    private val maxCachedAgeMs = TimeUnit.MINUTES.toMillis(30)

    fun hasForegroundPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @Suppress("MissingPermission")
    suspend fun currentOrRecent(context: Context): Location? {
        if (!hasForegroundPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val enabledProviders = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
            val providers = listOf("network", "fused", LocationManager.GPS_PROVIDER)
                .filter { it in enabledProviders }
            for (provider in providers) {
                requestCurrentLocation(context, manager, provider)?.let { return it }
            }
        }

        val now = System.currentTimeMillis()
        return runCatching {
            manager.getProviders(true)
                .asSequence()
                .filterNot { it == LocationManager.PASSIVE_PROVIDER }
                .mapNotNull { manager.getLastKnownLocation(it) }
                .filter { now - it.time in 0..maxCachedAgeMs }
                .maxByOrNull { it.time }
        }.getOrNull()
    }

    @android.annotation.SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(
        context: Context,
        manager: LocationManager,
        provider: String,
    ): Location? = withTimeoutOrNull(12_000) {
        suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            try {
                manager.getCurrentLocation(provider, cancellation, context.mainExecutor) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }
}
