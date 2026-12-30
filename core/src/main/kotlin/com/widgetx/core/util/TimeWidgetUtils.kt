package com.widgetx.core.util

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Shared pure-Kotlin formatters for countdown targets and world clock time zones.
 * Used identically by Compose previews, Glance Home Screen widgets, and unit tests.
 */
object TimeWidgetUtils {
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val availableZoneIds: Set<String> by lazy { TimeZone.getAvailableIDs().toSet() }

    fun isValidIsoDate(value: String): Boolean {
        if (!isoDateRegex.matches(value)) return false
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(value) != null
        }.getOrDefault(false)
    }

    fun isValidTimeZone(zoneId: String): Boolean = zoneId in availableZoneIds

    fun formatCountdown(targetIsoDate: String, nowMillis: Long = System.currentTimeMillis()): String {
        val targetMillis = runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getDefault()
            }
            sdf.parse(targetIsoDate)?.time
        }.getOrNull() ?: return "Invalid date"

        val diffMillis = targetMillis - nowMillis
        if (diffMillis <= 0L) return "REACHED"

        val totalMinutes = diffMillis / 60_000L
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes / 60L) % 24L
        val minutes = totalMinutes % 60L
        return if (days > 0) "${days}d ${hours}h ${minutes}m"
        else "${hours}h ${minutes}m"
    }

    fun formatClock(
        timestampMillis: Long,
        use24Hour: Boolean,
        showSeconds: Boolean,
        timeZoneId: String? = null,
    ): String {
        val pattern = buildString {
            append(if (use24Hour) "HH:mm" else "hh:mm")
            if (showSeconds) append(":ss")
        }
        val sdf = SimpleDateFormat(pattern, Locale.getDefault())
        if (!timeZoneId.isNullOrBlank() && isValidTimeZone(timeZoneId)) {
            sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(timestampMillis)
    }

    fun formatDate(timestampMillis: Long, timeZoneId: String? = null): String {
        val sdf = SimpleDateFormat("EEE, MMM dd", Locale.getDefault())
        if (!timeZoneId.isNullOrBlank() && isValidTimeZone(timeZoneId)) {
            sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(timestampMillis).uppercase(Locale.getDefault())
    }

    fun formatUtcOffsetLabel(timeZoneId: String?, timestampMillis: Long = System.currentTimeMillis()): String {
        if (timeZoneId.isNullOrBlank() || !isValidTimeZone(timeZoneId)) return ""
        val tz = TimeZone.getTimeZone(timeZoneId)
        val offsetMinutes = tz.getOffset(timestampMillis) / 60_000
        val sign = if (offsetMinutes >= 0) "+" else "-"
        val absMin = abs(offsetMinutes)
        val h = absMin / 60
        val m = absMin % 60
        return if (m == 0) "UTC$sign$h" else String.format(Locale.US, "UTC%s%d:%02d", sign, h, m)
    }
}
