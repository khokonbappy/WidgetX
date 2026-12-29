package com.widgetx.host

/**
 * Contract for Phase 3 Android AppWidgetHost / GlanceAppWidget instance binding.
 */
data class HostWidgetInstance(
    val appWidgetId: Int,
    val specId: String,
    val widthDp: Int,
    val heightDp: Int,
)
