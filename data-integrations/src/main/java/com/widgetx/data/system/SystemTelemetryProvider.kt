package com.widgetx.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.widgetx.data.external.ExternalDataCache
import com.widgetx.data.model.WidgetRuntimeData
import java.io.File
import java.util.Locale

/**
 * Collects real device telemetry using sanctioned Android system APIs (no extra runtime permissions).
 * Gracefully falls back to null / "Unavailable" / "Sampling…" if any metric cannot be read.
 */
class SystemTelemetryProvider(private val context: Context) {

    fun snapshot(): WidgetRuntimeData {
        val nowMs = System.currentTimeMillis()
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

        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
        val batteryHealthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Volt"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val batteryVoltageV = if (voltageMv > 0) voltageMv / 1000f else null

        val pluggedCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val batteryPlugLabel = when (pluggedCode) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Power"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            else -> "Battery"
        }

        val (ramPct, ramSummary) = readMemory()
        val (storagePct, storageSummary) = readStorage()
        val (netType, netConnected) = readNetwork()
        val (downSpeed, upSpeed) = readNetworkSpeed(netConnected)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val cpuInfoLabel = "$cpuCores Cores · $abi"
        val cpuUsagePct = readCpuUsageBestEffort()
        val uptimeLabel = TelemetryFormatter.formatUptime(SystemClock.elapsedRealtime())

        val cachedWeather = runCatching { ExternalDataCache(context).getWeather() }.getOrNull()
        val isWeatherStale = cachedWeather != null &&
            (nowMs - cachedWeather.fetchedAtMillis) > ExternalDataCache.STALE_THRESHOLD_MILLIS

        return WidgetRuntimeData(
            timestampMillis = nowMs,
            batteryPercent = batteryPercent,
            batteryStatusLabel = batteryStatusLabel,
            batteryTempC = batteryTempC,
            batteryHealthLabel = batteryHealthLabel,
            batteryVoltageV = batteryVoltageV,
            batteryPlugLabel = batteryPlugLabel,
            isCharging = isCharging,
            ramUsedPercent = ramPct,
            ramSummary = ramSummary,
            storageUsedPercent = storagePct,
            storageSummary = storageSummary,
            cpuInfoLabel = cpuInfoLabel,
            cpuUsagePercent = cpuUsagePct,
            systemUptimeLabel = uptimeLabel,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            sdkInt = Build.VERSION.SDK_INT,
            networkType = netType,
            networkConnected = netConnected,
            networkDownSpeedLabel = downSpeed,
            networkUpSpeedLabel = upSpeed,
            weatherTempLabel = cachedWeather?.let { String.format(Locale.US, "%.1f°C", it.temperatureC) },
            weatherFeelsLikeLabel = cachedWeather?.feelsLikeC?.let { String.format(Locale.US, "Feels %.1f°C", it) },
            weatherConditionLabel = cachedWeather?.let {
                val base = "${it.conditionLabel} · ${it.locationLabel}"
                if (isWeatherStale) "$base (stale)" else base
            },
            weatherHumidityLabel = cachedWeather?.humidityPercent?.let { "$it%" },
            weatherWindLabel = cachedWeather?.windSpeedKmh?.let { String.format(Locale.US, "%.1f km/h", it) },
            weatherHourlyLabel = cachedWeather?.let { TelemetryFormatter.formatHourlySummary(it.hourlyPoints) },
            weatherForecastLabel = cachedWeather?.let { TelemetryFormatter.formatForecastSummary(it.forecastDays, maxDays = 7) },
            weatherSourceLabel = cachedWeather?.sourceLabel,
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

    private fun readNetworkSpeed(connected: Boolean): Pair<String, String> = runCatching {
        if (!connected) return@runCatching Pair("0 B/s", "0 B/s")
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
            return@runCatching Pair("Unavailable", "Unavailable")
        }
        val elapsed = SystemClock.elapsedRealtime()
        val prefs = context.getSharedPreferences(TRAFFIC_PREFS, Context.MODE_PRIVATE)
        val prevRx = prefs.getLong("rx", -1L)
        val prevTx = prefs.getLong("tx", -1L)
        val prevElapsed = prefs.getLong("t", -1L)

        prefs.edit()
            .putLong("rx", rx)
            .putLong("tx", tx)
            .putLong("t", elapsed)
            .apply()

        val dtMs = elapsed - prevElapsed
        if (prevRx < 0L || prevTx < 0L || prevElapsed < 0L || dtMs < 500L || rx < prevRx || tx < prevTx) {
            return@runCatching Pair("Sampling…", "Sampling…")
        }
        val dtSec = dtMs / 1000.0
        val downBps = (rx - prevRx) / dtSec
        val upBps = (tx - prevTx) / dtSec
        Pair(TelemetryFormatter.formatBytesPerSec(downBps), TelemetryFormatter.formatBytesPerSec(upBps))
    }.getOrDefault(Pair("Unavailable", "Unavailable"))

    /**
     * Reads real /proc/stat delta when permitted by Android OS; returns null cleanly on newer
     * SELinux-restricted devices (never fabricates a fake CPU usage percentage).
     */
    private fun readCpuUsageBestEffort(): Int? = runCatching {
        val file = File("/proc/stat")
        if (!file.canRead()) return@runCatching null
        val firstLine = file.bufferedReader().use { it.readLine() } ?: return@runCatching null
        if (!firstLine.startsWith("cpu ")) return@runCatching null
        val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (parts.size < 4) return@runCatching null
        val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
        val total = parts.sum()
        val prefs = context.getSharedPreferences(TRAFFIC_PREFS, Context.MODE_PRIVATE)
        val prevIdle = prefs.getLong("cpu_idle", -1L)
        val prevTotal = prefs.getLong("cpu_total", -1L)
        prefs.edit().putLong("cpu_idle", idle).putLong("cpu_total", total).apply()
        val dTotal = total - prevTotal
        val dIdle = idle - prevIdle
        if (prevTotal < 0L || dTotal <= 0L || dIdle < 0L || dIdle > dTotal) return@runCatching null
        (((dTotal - dIdle) * 100L) / dTotal).toInt().coerceIn(0, 100)
    }.getOrNull()

    private fun formatGb(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f", gb)
    }

    private companion object {
        const val TRAFFIC_PREFS = "widgetx_telemetry_delta"
    }
}
