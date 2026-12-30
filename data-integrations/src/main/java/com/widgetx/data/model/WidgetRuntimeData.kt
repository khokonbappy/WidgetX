package com.widgetx.data.model

/**
 * Snapshot of real runtime data collected from Android system APIs and cached live feeds.
 * Unconfigured or restricted fields remain null / honest status labels (never hardcoded fake data).
 */
data class WidgetRuntimeData(
    val timestampMillis: Long = System.currentTimeMillis(),
    val batteryPercent: Int? = null,
    val batteryStatusLabel: String = "Unknown",
    val batteryTempC: Float? = null,
    val batteryHealthLabel: String = "Unknown",
    val batteryVoltageV: Float? = null,
    val batteryPlugLabel: String = "Battery",
    val isCharging: Boolean = false,
    val ramUsedPercent: Int? = null,
    val ramSummary: String = "Unavailable",
    val storageUsedPercent: Int? = null,
    val storageSummary: String = "Unavailable",
    val cpuInfoLabel: String = "Unknown",
    val cpuUsagePercent: Int? = null,
    val systemUptimeLabel: String = "Unavailable",
    val deviceModel: String = "Android Device",
    val androidVersion: String = "Unknown",
    val sdkInt: Int = 0,
    val networkType: String = "Offline",
    val networkConnected: Boolean = false,
    val networkDownSpeedLabel: String = "Sampling…",
    val networkUpSpeedLabel: String = "Sampling…",
    val weatherTempLabel: String? = null,
    val weatherFeelsLikeLabel: String? = null,
    val weatherConditionLabel: String? = null,
    val weatherHumidityLabel: String? = null,
    val weatherWindLabel: String? = null,
    val weatherHourlyLabel: String? = null,
    val weatherForecastLabel: String? = null,
    val weatherSourceLabel: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val nextCalendarEvent: String? = null,
)
