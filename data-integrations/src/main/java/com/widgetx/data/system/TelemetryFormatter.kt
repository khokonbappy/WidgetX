package com.widgetx.data.system

import com.widgetx.data.model.ForecastDay
import com.widgetx.data.model.HourlyForecastPoint
import java.util.Locale

/**
 * Pure-Kotlin formatting helpers for real device telemetry, hourly, and 7-day forecast lines.
 */
object TelemetryFormatter {

    fun formatBytesPerSec(bytesPerSec: Double): String {
        val safe = bytesPerSec.coerceAtLeast(0.0)
        return when {
            safe >= 1_048_576.0 -> String.format(Locale.US, "%.1f MB/s", safe / 1_048_576.0)
            safe >= 1024.0 -> String.format(Locale.US, "%.0f KB/s", safe / 1024.0)
            safe > 0.0 -> String.format(Locale.US, "%.0f B/s", safe)
            else -> "0 B/s"
        }
    }

    fun formatUptime(elapsedMillis: Long): String {
        val totalMinutes = (elapsedMillis / 60_000L).coerceAtLeast(0L)
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes / 60L) % 24L
        val minutes = totalMinutes % 60L
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${minutes}m"
            else -> "${minutes}m"
        }
    }

    fun formatHourlySummary(points: List<HourlyForecastPoint>): String? {
        if (points.isEmpty()) return null
        return points.take(6).joinToString(" · ") { pt ->
            String.format(Locale.US, "%s %.0f°", pt.hourLabel, pt.temperatureC)
        }
    }

    fun formatForecastSummary(days: List<ForecastDay>, maxDays: Int = 7): String? {
        if (days.isEmpty()) return null
        return days.take(maxDays).joinToString(" | ") { day ->
            val shortDate = day.isoDate.takeLast(5) // MM-DD
            String.format(Locale.US, "%s %.0f°/%.0f°", shortDate, day.tempMaxC, day.tempMinC)
        }
    }
}
