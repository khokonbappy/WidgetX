package com.widgetx.data.model

/**
 * Snapshot of real runtime data collected from Android system APIs.
 * Optional external API fields remain null until configured/fetched (never hardcoded fake data).
 */
data class WidgetRuntimeData(
    val timestampMillis: Long = System.currentTimeMillis(),
    val batteryPercent: Int? = null,
    val batteryStatusLabel: String = "Unknown",
    val batteryTempC: Float? = null,
    val isCharging: Boolean = false,
    val ramUsedPercent: Int? = null,
    val ramSummary: String = "Unavailable",
    val storageUsedPercent: Int? = null,
    val storageSummary: String = "Unavailable",
    val deviceModel: String = "Android Device",
    val androidVersion: String = "Unknown",
    val sdkInt: Int = 0,
    val networkType: String = "Offline",
    val networkConnected: Boolean = false,
    val weatherTempLabel: String? = null,
    val weatherConditionLabel: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val nextCalendarEvent: String? = null,
)
