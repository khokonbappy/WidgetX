package com.widgetx.data.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val isPrecise: Boolean,
    val provider: String,
)

/**
 * Battery-efficient one-shot Android LocationManager helper supporting precise GPS
 * (ACCESS_FINE_LOCATION) with graceful approximate (ACCESS_COARSE_LOCATION) fallback.
 * Uses zero continuous polling loops and zero Google Play Services dependencies.
 */
object DeviceLocationHelper {

    fun hasFineLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    fun hasAnyLocationPermission(context: Context): Boolean =
        hasFineLocationPermission(context) ||
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

    fun hasMovedSignificantly(
        prevLat: Double,
        prevLon: Double,
        newLat: Double,
        newLon: Double,
        thresholdMeters: Float = 1_000f,
    ): Boolean {
        val result = FloatArray(1)
        Location.distanceBetween(prevLat, prevLon, newLat, newLon, result)
        return result[0] >= thresholdMeters
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchBestCoordinates(context: Context): DeviceCoordinates? {
        val hasFine = hasFineLocationPermission(context)
        if (!hasFine && !hasAnyLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            if (hasFine) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        // Fast path: recent cached fix (< 10 min for precise, < 30 min for coarse)
        val cached = candidateProviders.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        val maxCacheAgeMs = if (hasFine) 10L * 60L * 1000L else 30L * 60L * 1000L
        if (cached != null && (System.currentTimeMillis() - cached.time) < maxCacheAgeMs) {
            return cached.toCoords(hasFine)
        }

        // One-shot fix on API 30+ with conservative 12s timeout to protect battery
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = candidateProviders.firstOrNull { p ->
                runCatching { manager.isProviderEnabled(p) }.getOrDefault(false)
            }
            if (activeProvider != null) {
                val fresh: Location? = withTimeoutOrNull(12_000L) {
                    suspendCancellableCoroutine { cont ->
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        runCatching {
                            manager.getCurrentLocation(
                                activeProvider,
                                signal,
                                ContextCompat.getMainExecutor(context),
                            ) { loc -> if (cont.isActive) cont.resume(loc) }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return fresh.toCoords(hasFine)
            }
        }

        return cached?.toCoords(hasFine)
    }

    private fun Location.toCoords(hasFine: Boolean): DeviceCoordinates =
        DeviceCoordinates(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            isPrecise = hasFine && accuracy in 0.1f..200f,
            provider = provider ?: "unknown",
        )
}
