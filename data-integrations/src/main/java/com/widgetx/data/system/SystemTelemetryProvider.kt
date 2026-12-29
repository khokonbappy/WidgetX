package com.widgetx.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.widgetx.data.external.ExternalDataCache
import com.widgetx.data.model.WidgetRuntimeData
import java.util.Locale

/**
 * Collects real device telemetry using sanctioned Android system APIs.
 * Gracefully falls back to null / "Unavailable" if any metric cannot be read.
 */
class SystemTelemetryProvider(private val context: Context) {

    fun snapshot(): WidgetRuntimeData {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val batteryPercent = batteryIntent?.let { intent ->
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) (level * 100) / scale else null
        }

        val batteryStatusCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = batteryStatusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
            batteryStatusCode == BatteryManager.BATTERY_STATUS_FULL
        val batteryStatusLabel = when (batteryStatusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val batteryTempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -500) tempTenths / 10f else null

        val (ramPct, ramSummary) = readMemory()
        val (storagePct, storageSummary) = readStorage()
        val (netType, netConnected) = readNetwork()
        val cachedWeather = runCatching { ExternalDataCache(context).getWeather() }.getOrNull()
        val isWeatherStale = cachedWeather != null &&
            (System.currentTimeMillis() - cachedWeather.fetchedAtMillis) > ExternalDataCache.STALE_THRESHOLD_MILLIS

        return WidgetRuntimeData(
            timestampMillis = System.currentTimeMillis(),
            batteryPercent = batteryPercent,
            batteryStatusLabel = batteryStatusLabel,
            batteryTempC = batteryTempC,
            isCharging = isCharging,
            ramUsedPercent = ramPct,
            ramSummary = ramSummary,
            storageUsedPercent = storagePct,
            storageSummary = storageSummary,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            sdkInt = Build.VERSION.SDK_INT,
            networkType = netType,
            networkConnected = netConnected,
            weatherTempLabel = cachedWeather?.let { String.format(Locale.US, "%.1f°C", it.temperatureC) },
            weatherConditionLabel = cachedWeather?.let {
                val base = "${it.conditionLabel} · ${it.locationLabel}"
                if (isWeatherStale) "$base (stale)" else base
            },
        )
    }

    private fun readMemory(): Pair<Int?, String> = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching Pair(null, "Unavailable")
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem
        val used = (total - info.availMem).coerceAtLeast(0L)
        val pct = if (total > 0L) ((used * 100L) / total).toInt().coerceIn(0, 100) else null
        val summary = "${formatGb(used)} / ${formatGb(total)} GB"
        Pair(pct, summary)
    }.getOrDefault(Pair(null, "Unavailable"))

    private fun readStorage(): Pair<Int?, String> = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val used = (total - stat.availableBytes).coerceAtLeast(0L)
        val pct = if (total > 0L) ((used * 100L) / total).toInt().coerceIn(0, 100) else null
        val summary = "${formatGb(used)} / ${formatGb(total)} GB"
        Pair(pct, summary)
    }.getOrDefault(Pair(null, "Unavailable"))

    private fun readNetwork(): Pair<String, Boolean> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching Pair("Unknown", false)
        val active = cm.activeNetwork ?: return@runCatching Pair("Offline", false)
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching Pair("Offline", false)
        val connected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            connected -> "Online"
            else -> "Offline"
        }
        Pair(type, connected)
    }.getOrDefault(Pair("Unknown", false))

    private fun formatGb(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f", gb)
    }
}
