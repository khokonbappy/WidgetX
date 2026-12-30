package com.widgetx.renderer

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.widgetx.core.model.BackgroundType
import com.widgetx.core.model.LayoutOrientation
import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.util.TimeWidgetUtils
import com.widgetx.data.model.WidgetRuntimeData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Jetpack Glance renderer that maps a validated WidgetSpec + live WidgetRuntimeData
 * to actual Android Home Screen RemoteViews via Glance.
 */
@Composable
fun WidgetXGlanceContent(
    context: Context,
    spec: WidgetSpec,
    runtimeData: WidgetRuntimeData,
    appWidgetId: Int,
    customTitle: String = "",
    onRefreshAction: Action? = null,
) {
    val safeSpec = WidgetRendererGate.validateForHost(spec)
    if (safeSpec == null) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(18.dp)
                .background(Color(0xFF2B0F1A))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "WIDGET X: Invalid spec",
                style = TextStyle(color = ColorProvider(Color(0xFFFFB4C2)), fontSize = 12.sp),
            )
        }
        return
    }

    val radiusDp = safeSpec.dimensions.cornerRadiusDp.dp
    val bgPrimary = parseComposeColor(safeSpec.background.primaryColorHex, Color(0xFF0A0E1A))
    val borderColor = parseComposeColor(safeSpec.border.colorHex, Color(0xFF00E5FF))
    val effectiveBg = when (safeSpec.background.type) {
        BackgroundType.TRANSPARENT -> Color.Transparent
        BackgroundType.GLASSMORPHIC -> bgPrimary.copy(alpha = (safeSpec.background.opacity * 0.76f).coerceIn(0f, 1f))
        BackgroundType.SOLID,
        BackgroundType.LINEAR_GRADIENT -> bgPrimary.copy(alpha = safeSpec.background.opacity.coerceIn(0f, 1f))
    }

    val rootAction = resolveGlanceAction(
        context = context,
        action = safeSpec.defaultAction ?: WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
        appWidgetId = appWidgetId,
        onRefreshAction = onRefreshAction,
    )

    val outerModifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(radiusDp)
        .then(
            if (safeSpec.border.enabled && safeSpec.border.widthDp > 0f) {
                GlanceModifier
                    .background(borderColor.copy(alpha = safeSpec.border.opacity.coerceIn(0f, 1f)))
                    .padding(safeSpec.border.widthDp.coerceAtMost(3f).dp)
            } else {
                GlanceModifier
            }
        )
        .then(if (rootAction != null) GlanceModifier.clickable(rootAction) else GlanceModifier)

    val innerRadius = (safeSpec.dimensions.cornerRadiusDp - if (safeSpec.border.enabled) 1 else 0)
        .coerceAtLeast(0).dp

    Box(modifier = outerModifier) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(innerRadius)
                .background(effectiveBg)
                .padding(
                    horizontal = safeSpec.padding.horizontalDp.dp,
                    vertical = safeSpec.padding.verticalDp.dp,
                ),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            if (customTitle.isNotBlank()) {
                val accent = parseComposeColor(safeSpec.palette.primaryHex, Color(0xFF00E5FF))
                Text(
                    text = customTitle.uppercase(Locale.getDefault()),
                    style = TextStyle(
                        color = ColorProvider(accent),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.height(4.dp))
            }

            safeSpec.components.forEachIndexed { index, component ->
                RenderGlanceComponent(
                    context = context,
                    component = component,
                    spec = safeSpec,
                    data = runtimeData,
                    appWidgetId = appWidgetId,
                    onRefreshAction = onRefreshAction,
                )
                if (index < safeSpec.components.lastIndex) {
                    Spacer(GlanceModifier.height(5.dp))
                }
            }

            if (onRefreshAction != null) {
                Spacer(GlanceModifier.height(4.dp))
                val muted = parseComposeColor(safeSpec.palette.onSurfaceMutedHex, Color(0xFF9AA4BF))
                val updatedAt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(runtimeData.timestampMillis))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Horizontal.End,
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = "↻ $updatedAt",
                        style = TextStyle(color = ColorProvider(muted.copy(alpha = 0.8f)), fontSize = 10.sp),
                        modifier = GlanceModifier.clickable(onRefreshAction),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderGlanceComponent(
    context: Context,
    component: WidgetComponent,
    spec: WidgetSpec,
    data: WidgetRuntimeData,
    appWidgetId: Int,
    onRefreshAction: Action?,
    extraModifier: GlanceModifier = GlanceModifier,
) {
    val defaultText = parseComposeColor(spec.palette.onSurfaceHex, Color(0xFFF4F7FF))
    val mutedText = parseComposeColor(spec.palette.onSurfaceMutedHex, Color(0xFF9AA4BF))
    val accent = parseComposeColor(spec.palette.primaryHex, Color(0xFF00E5FF))

    val clickAction = component.action?.let {
        resolveGlanceAction(context, it, appWidgetId, onRefreshAction)
    }
    val clickMod = if (clickAction != null) extraModifier.clickable(clickAction) else extraModifier

    when (component) {
        is WidgetComponent.Text -> {
            val content = resolveBinding(component.binding, data).ifEmpty { component.text }
            Text(
                text = content,
                style = TextStyle(
                    color = ColorProvider(component.colorHex?.let { parseComposeColor(it, defaultText) } ?: defaultText),
                    fontSize = component.sizeSp.coerceIn(10f, 32f).sp,
                    fontWeight = if (component.bold) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = component.maxLines,
                modifier = clickMod,
            )
        }

        is WidgetComponent.Clock -> {
            val timeStr = TimeWidgetUtils.formatClock(
                timestampMillis = data.timestampMillis,
                use24Hour = component.use24Hour,
                showSeconds = component.showSeconds,
                timeZoneId = component.timeZoneId,
            )
            val dateStr = TimeWidgetUtils.formatDate(data.timestampMillis, component.timeZoneId)
            val tzTag = TimeWidgetUtils.formatUtcOffsetLabel(component.timeZoneId, data.timestampMillis)
            val accentColor = component.accentHex?.let { parseComposeColor(it, accent) } ?: mutedText
            Column(modifier = clickMod) {
                if (component.label.isNotBlank()) {
                    val hdr = if (tzTag.isNotEmpty()) "${component.label} · $tzTag" else component.label
                    Text(
                        text = hdr.uppercase(Locale.getDefault()),
                        style = TextStyle(color = ColorProvider(accentColor), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Text(
                    text = timeStr,
                    style = TextStyle(
                        color = ColorProvider(component.colorHex?.let { parseComposeColor(it, defaultText) } ?: defaultText),
                        fontSize = component.sizeSp.coerceIn(16f, 40f).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                if (component.showDate) {
                    Text(
                        text = dateStr,
                        style = TextStyle(color = ColorProvider(accentColor), fontSize = 10.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }

        is WidgetComponent.BatteryIndicator -> {
            val tint = component.colorHex?.let { parseComposeColor(it, accent) } ?: accent
            val pctText = data.batteryPercent?.let { "$it%" } ?: "--%"
            val tempSuffix = data.batteryTempC?.let { " · ${"%.1f".format(Locale.US, it)}°C" } ?: ""
            Row(
                modifier = GlanceModifier.fillMaxWidth().then(clickMod),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Text(
                    text = if (data.isCharging) "⚡" else "▮",
                    style = TextStyle(color = ColorProvider(tint), fontSize = 18.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(GlanceModifier.width(8.dp))
                Column {
                    if (component.showPercentage) {
                        Text(
                            text = pctText,
                            style = TextStyle(color = ColorProvider(defaultText), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                    if (component.showStatus) {
                        Text(
                            text = "${data.batteryStatusLabel}$tempSuffix",
                            style = TextStyle(color = ColorProvider(mutedText), fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        is WidgetComponent.ProgressBar -> {
            val barColor = component.colorHex?.let { parseComposeColor(it, accent) } ?: accent
            val trackColor = parseComposeColor(component.trackColorHex, Color(0xFF1F2937))
            val fraction = when (component.binding) {
                WidgetDataBinding.BATTERY_PERCENT -> (data.batteryPercent ?: 0) / 100f
                WidgetDataBinding.RAM_USED_PERCENT -> (data.ramUsedPercent ?: 0) / 100f
                WidgetDataBinding.STORAGE_USED_PERCENT -> (data.storageUsedPercent ?: 0) / 100f
                WidgetDataBinding.CPU_USAGE_PERCENT -> (data.cpuUsagePercent ?: 0) / 100f
                else -> component.value
            }.coerceIn(0f, 1f)

            val valueText = when (component.binding) {
                WidgetDataBinding.BATTERY_PERCENT -> data.batteryPercent?.let { "$it%" } ?: "--"
                WidgetDataBinding.RAM_USED_PERCENT -> data.ramUsedPercent?.let { "$it%" } ?: "--"
                WidgetDataBinding.STORAGE_USED_PERCENT -> data.storageUsedPercent?.let { "$it%" } ?: "--"
                WidgetDataBinding.CPU_USAGE_PERCENT -> data.cpuUsagePercent?.let { "$it%" } ?: "OS Locked"
                else -> "${(fraction * 100).toInt()}%"
            }

            Column(modifier = GlanceModifier.fillMaxWidth().then(clickMod)) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = component.label.ifEmpty { "STATUS" },
                        style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.defaultWeight(),
                        maxLines = 1,
                    )
                    Text(
                        text = valueText,
                        style = TextStyle(color = ColorProvider(defaultText), fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Spacer(GlanceModifier.height(3.dp))
                LinearProgressIndicator(
                    progress = fraction,
                    modifier = GlanceModifier.fillMaxWidth().height(component.heightDp.coerceIn(4, 14).dp),
                    color = ColorProvider(barColor),
                    backgroundColor = ColorProvider(trackColor),
                )
            }
        }

        is WidgetComponent.Icon -> {
            val tint = component.tintHex?.let { parseComposeColor(it, accent) } ?: accent
            Text(
                text = glyphForIcon(component.iconName),
                style = TextStyle(color = ColorProvider(tint), fontSize = component.sizeDp.coerceIn(12, 24).sp),
                modifier = clickMod,
            )
        }

        is WidgetComponent.Shape -> {
            val fill = component.colorHex?.let { parseComposeColor(it, accent) } ?: accent
            val widthMod = component.widthDp?.let { GlanceModifier.width(it.dp) } ?: GlanceModifier.fillMaxWidth()
            Box(
                modifier = widthMod
                    .height(component.heightDp.coerceIn(1, 12).dp)
                    .cornerRadius(component.cornerRadiusDp.dp)
                    .background(fill.copy(alpha = component.opacity.coerceIn(0f, 1f))),
            ) {}
        }

        is WidgetComponent.Image -> {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .cornerRadius(component.cornerRadiusDp.dp)
                    .background(Color(0x22FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (component.uri.isBlank()) "Image Slot" else component.contentDescription.ifEmpty { "Local Image" },
                    style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }

        is WidgetComponent.WeatherInfo -> {
            val tint = component.accentHex?.let { parseComposeColor(it, accent) } ?: accent
            Column(modifier = clickMod) {
                Text(
                    text = (data.weatherTempLabel ?: "No API") +
                        (data.weatherFeelsLikeLabel?.let { " · $it" } ?: ""),
                    style = TextStyle(color = ColorProvider(tint), fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (component.showCondition) {
                    val src = data.weatherSourceLabel?.let { " [$it]" } ?: ""
                    Text(
                        text = (data.weatherConditionLabel ?: "Set city/GPS in Settings") + src,
                        style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
                if (component.showDetails && (data.weatherHumidityLabel != null || data.weatherWindLabel != null)) {
                    val details = listOfNotNull(
                        data.weatherHumidityLabel?.let { "H:$it" },
                        data.weatherWindLabel?.let { "W:$it" },
                    ).joinToString(" · ")
                    Text(
                        text = details,
                        style = TextStyle(color = ColorProvider(tint), fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
                if (component.showForecast && data.weatherHourlyLabel != null) {
                    Text(
                        text = data.weatherHourlyLabel.orEmpty(),
                        style = TextStyle(color = ColorProvider(tint), fontSize = 9.sp),
                        maxLines = 1,
                    )
                }
                if (component.showForecast && data.weatherForecastLabel != null) {
                    Text(
                        text = data.weatherForecastLabel.orEmpty(),
                        style = TextStyle(color = ColorProvider(mutedText), fontSize = 9.sp),
                        maxLines = 2,
                    )
                }
            }
        }

        is WidgetComponent.MusicControls -> {
            val tint = component.accentHex?.let { parseComposeColor(it, accent) } ?: accent
            Row(
                modifier = GlanceModifier.fillMaxWidth().then(clickMod),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = data.musicTitle ?: "No Active Media",
                        style = TextStyle(color = ColorProvider(defaultText), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Text(
                        text = data.musicArtist ?: "Media binding optional",
                        style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
                Text(
                    text = "⏮  ▶  ⏭",
                    style = TextStyle(color = ColorProvider(tint), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
            }
        }

        is WidgetComponent.CalendarInfo -> {
            val tint = component.accentHex?.let { parseComposeColor(it, accent) } ?: accent
            Column(modifier = clickMod) {
                Text(
                    text = data.nextCalendarEvent ?: "No Calendar Access",
                    style = TextStyle(color = ColorProvider(tint), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(data.timestampMillis)),
                    style = TextStyle(color = ColorProvider(mutedText), fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }

        is WidgetComponent.Countdown -> {
            val tint = component.accentHex?.let { parseComposeColor(it, accent) } ?: accent
            val remaining = TimeWidgetUtils.formatCountdown(component.targetIsoDate, data.timestampMillis)
            Column(modifier = clickMod) {
                Text(
                    text = "${component.label.uppercase(Locale.getDefault())} · ${component.targetIsoDate}",
                    style = TextStyle(color = ColorProvider(tint), fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = remaining,
                    style = TextStyle(color = ColorProvider(defaultText), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        is WidgetComponent.MetricTile -> {
            val tint = component.accentHex?.let { parseComposeColor(it, accent) } ?: accent
            val value = resolveBinding(component.binding, data).ifEmpty { component.fallbackValue }
            Column(
                modifier = clickMod
                    .cornerRadius(8.dp)
                    .background(tint.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Text(
                    text = component.label.uppercase(Locale.getDefault()),
                    style = TextStyle(color = ColorProvider(tint), fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = TextStyle(color = ColorProvider(defaultText), fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        is WidgetComponent.Container -> {
            if (component.orientation == LayoutOrientation.ROW) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().then(clickMod),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    component.children.forEachIndexed { idx, child ->
                        val childMod = if (child is WidgetComponent.MetricTile || child is WidgetComponent.Countdown) {
                            GlanceModifier.defaultWeight()
                        } else GlanceModifier
                        RenderGlanceComponent(context, child, spec, data, appWidgetId, onRefreshAction, childMod)
                        if (idx < component.children.lastIndex) {
                            Spacer(GlanceModifier.width(component.spacingDp.coerceAtMost(8).dp))
                        }
                    }
                }
            } else {
                Column(modifier = GlanceModifier.fillMaxWidth().then(clickMod)) {
                    component.children.forEachIndexed { idx, child ->
                        RenderGlanceComponent(context, child, spec, data, appWidgetId, onRefreshAction)
                        if (idx < component.children.lastIndex) {
                            Spacer(GlanceModifier.height(component.spacingDp.coerceAtMost(8).dp))
                        }
                    }
                }
            }
        }
    }
}

private fun resolveGlanceAction(
    context: Context,
    action: WidgetAction,
    appWidgetId: Int,
    onRefreshAction: Action?,
): Action? {
    if (action.type == WidgetActionType.REFRESH_WIDGET) return onRefreshAction
    val intent = WidgetLaunchExtras.buildIntent(context, action, appWidgetId) ?: return null
    return actionStartActivity(intent)
}

private fun resolveBinding(binding: WidgetDataBinding, data: WidgetRuntimeData): String = when (binding) {
    WidgetDataBinding.NONE -> ""
    WidgetDataBinding.TIME_24H -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(data.timestampMillis))
    WidgetDataBinding.TIME_12H -> SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(data.timestampMillis))
    WidgetDataBinding.TIME_SECONDS -> SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(data.timestampMillis))
    WidgetDataBinding.DATE_FULL -> SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date(data.timestampMillis)).uppercase(Locale.getDefault())
    WidgetDataBinding.DATE_SHORT -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(data.timestampMillis)).uppercase(Locale.getDefault())
    WidgetDataBinding.DAY_OF_WEEK -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(data.timestampMillis)).uppercase(Locale.getDefault())
    WidgetDataBinding.BATTERY_PERCENT -> data.batteryPercent?.let { "$it%" } ?: "--%"
    WidgetDataBinding.BATTERY_STATUS -> data.batteryStatusLabel
    WidgetDataBinding.BATTERY_TEMP -> data.batteryTempC?.let { "${"%.1f".format(Locale.US, it)}°C" } ?: "--°C"
    WidgetDataBinding.BATTERY_HEALTH -> data.batteryHealthLabel
    WidgetDataBinding.BATTERY_VOLTAGE -> data.batteryVoltageV?.let { "${"%.2f".format(Locale.US, it)}V" } ?: "--V"
    WidgetDataBinding.BATTERY_PLUG_TYPE -> data.batteryPlugLabel
    WidgetDataBinding.RAM_USED_PERCENT -> data.ramUsedPercent?.let { "$it%" } ?: "--%"
    WidgetDataBinding.RAM_SUMMARY -> data.ramSummary
    WidgetDataBinding.STORAGE_USED_PERCENT -> data.storageUsedPercent?.let { "$it%" } ?: "--%"
    WidgetDataBinding.STORAGE_SUMMARY -> data.storageSummary
    WidgetDataBinding.CPU_INFO -> data.cpuInfoLabel
    WidgetDataBinding.CPU_USAGE_PERCENT -> data.cpuUsagePercent?.let { "$it%" } ?: "OS Locked"
    WidgetDataBinding.SYSTEM_UPTIME -> data.systemUptimeLabel
    WidgetDataBinding.DEVICE_MODEL -> data.deviceModel
    WidgetDataBinding.ANDROID_VERSION -> data.androidVersion
    WidgetDataBinding.NETWORK_TYPE -> data.networkType
    WidgetDataBinding.NETWORK_STATUS -> if (data.networkConnected) "Connected" else "Offline"
    WidgetDataBinding.NETWORK_DOWN_SPEED -> data.networkDownSpeedLabel
    WidgetDataBinding.NETWORK_UP_SPEED -> data.networkUpSpeedLabel
    WidgetDataBinding.WEATHER_TEMP -> data.weatherTempLabel ?: "No API"
    WidgetDataBinding.WEATHER_FEELS_LIKE -> data.weatherFeelsLikeLabel ?: "--"
    WidgetDataBinding.WEATHER_CONDITION -> data.weatherConditionLabel ?: "Not set"
    WidgetDataBinding.WEATHER_HUMIDITY -> data.weatherHumidityLabel ?: "--"
    WidgetDataBinding.WEATHER_WIND -> data.weatherWindLabel ?: "--"
    WidgetDataBinding.WEATHER_HOURLY -> data.weatherHourlyLabel ?: "Sync weather in Settings"
    WidgetDataBinding.WEATHER_FORECAST -> data.weatherForecastLabel ?: "Set city in Settings"
    WidgetDataBinding.MUSIC_TITLE -> data.musicTitle ?: "No active track"
    WidgetDataBinding.MUSIC_ARTIST -> data.musicArtist ?: ""
    WidgetDataBinding.CALENDAR_NEXT_EVENT -> data.nextCalendarEvent ?: "No event"
}

private fun glyphForIcon(iconName: String): String = when (iconName.lowercase(Locale.ROOT)) {
    "bolt" -> "⚡"
    "battery" -> "▮"
    "clock" -> "◷"
    "wifi" -> "◈"
    "cpu", "memory" -> "▣"
    "storage" -> "▤"
    "music" -> "♪"
    "weather" -> "☁"
    "calendar" -> "▦"
    "shield" -> "⬡"
    "gaming" -> "◆"
    "spark" -> "✦"
    "globe" -> "◎"
    "heart" -> "♥"
    else -> "✦"
}

private fun parseComposeColor(hex: String, fallback: Color): Color = runCatching {
    Color(AndroidColor.parseColor(hex))
}.getOrDefault(fallback)
