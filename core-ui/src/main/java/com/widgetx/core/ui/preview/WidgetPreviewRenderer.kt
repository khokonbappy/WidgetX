package com.widgetx.core.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgetx.core.model.BackgroundType
import com.widgetx.core.model.LayoutOrientation
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetFontFamily
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.theme.OrbitronFamily
import com.widgetx.core.ui.theme.RajdhaniFamily
import com.widgetx.core.util.TimeWidgetUtils
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.data.model.WidgetRuntimeData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Renders a validated WidgetSpec using Jetpack Compose and live Android system runtime data.
 * Rejects unvalidated/malformed specs safely without crashing.
 */
@Composable
fun WidgetPreviewRenderer(
    spec: WidgetSpec,
    runtimeData: WidgetRuntimeData,
    modifier: Modifier = Modifier,
) {
    val validation = WidgetSpecValidator.validate(spec)
    val safeSpec = validation.spec
    if (safeSpec == null) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF2B0F1A))
                .border(1.dp, Color(0xFFF43F5E), RoundedCornerShape(18.dp))
                .padding(14.dp),
        ) {
            Text(
                text = "Invalid widget spec: ${validation.errors.firstOrNull()?.message ?: "unknown error"}",
                color = Color(0xFFFFB4C2),
                fontSize = 12.sp,
                fontFamily = RajdhaniFamily,
            )
        }
        return
    }

    val shape = RoundedCornerShape(safeSpec.dimensions.cornerRadiusDp.dp)
    val primaryBg = parseHex(safeSpec.background.primaryColorHex, Color(0xFF0A0E1A))
    val secondaryBg = parseHex(safeSpec.background.secondaryColorHex, Color(0xFF16102E))
    val borderColor = parseHex(safeSpec.border.colorHex, Color(0xFF00E5FF))

    val bgBrush = when (safeSpec.background.type) {
        BackgroundType.TRANSPARENT -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
        BackgroundType.SOLID -> Brush.linearGradient(
            listOf(
                primaryBg.copy(alpha = safeSpec.background.opacity),
                primaryBg.copy(alpha = safeSpec.background.opacity),
            )
        )
        BackgroundType.GLASSMORPHIC -> Brush.linearGradient(
            listOf(
                primaryBg.copy(alpha = safeSpec.background.opacity * 0.78f),
                secondaryBg.copy(alpha = safeSpec.background.opacity * 0.65f),
            )
        )
        BackgroundType.LINEAR_GRADIENT -> Brush.linearGradient(
            listOf(
                primaryBg.copy(alpha = safeSpec.background.opacity),
                secondaryBg.copy(alpha = safeSpec.background.opacity),
            )
        )
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .then(
                if (safeSpec.border.enabled) {
                    Modifier.border(
                        BorderStroke(safeSpec.border.widthDp.dp, borderColor.copy(alpha = safeSpec.border.opacity)),
                        shape,
                    )
                } else Modifier
            )
            .padding(
                horizontal = safeSpec.padding.horizontalDp.dp,
                vertical = safeSpec.padding.verticalDp.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        safeSpec.components.forEach { component ->
            RenderComponent(component, safeSpec, runtimeData)
        }
    }
}

@Composable
private fun RenderComponent(
    component: WidgetComponent,
    spec: WidgetSpec,
    data: WidgetRuntimeData,
    modifier: Modifier = Modifier,
) {
    val defaultText = parseHex(spec.palette.onSurfaceHex, Color(0xFFF4F7FF))
    val mutedText = parseHex(spec.palette.onSurfaceMutedHex, Color(0xFF9AA4BF))
    val accent = parseHex(spec.palette.primaryHex, Color(0xFF00E5FF))

    when (component) {
        is WidgetComponent.Text -> {
            val content = resolveBindingText(component.binding, data).ifEmpty { component.text }
            Text(
                text = content,
                color = component.colorHex?.let { parseHex(it, defaultText) } ?: defaultText,
                fontSize = component.sizeSp.sp,
                fontFamily = resolveFont(component.fontFamily ?: spec.typography.bodyFont),
                fontWeight = if (component.bold) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = component.letterSpacingSp.sp,
                maxLines = component.maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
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
            val accentColor = component.accentHex?.let { parseHex(it, accent) } ?: mutedText
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (component.label.isNotBlank()) {
                    val hdr = if (tzTag.isNotEmpty()) "${component.label} · $tzTag" else component.label
                    Text(
                        text = hdr.uppercase(Locale.getDefault()),
                        color = accentColor,
                        fontSize = 10.sp,
                        fontFamily = OrbitronFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                    )
                }
                Text(
                    text = timeStr,
                    color = component.colorHex?.let { parseHex(it, defaultText) } ?: defaultText,
                    fontSize = component.sizeSp.sp,
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    maxLines = 1,
                )
                if (component.showDate) {
                    Text(
                        text = dateStr,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.0.sp,
                        maxLines = 1,
                    )
                }
            }
        }

        is WidgetComponent.BatteryIndicator -> {
            val tint = component.colorHex?.let { parseHex(it, accent) } ?: accent
            val pctText = data.batteryPercent?.let { "$it%" } ?: "--%"
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (data.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = "Battery",
                    tint = tint,
                    modifier = Modifier.size(30.dp),
                )
                Column {
                    if (component.showPercentage) {
                        Text(
                            text = pctText,
                            color = defaultText,
                            fontSize = 24.sp,
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (component.showStatus) {
                        val tempSuffix = data.batteryTempC?.let { " · ${"%.1f".format(Locale.US, it)}°C" } ?: ""
                        Text(
                            text = "${data.batteryStatusLabel}$tempSuffix",
                            color = mutedText,
                            fontSize = 12.sp,
                            fontFamily = RajdhaniFamily,
                        )
                    }
                }
            }
        }

        is WidgetComponent.ProgressBar -> {
            val barColor = component.colorHex?.let { parseHex(it, accent) } ?: accent
            val trackColor = parseHex(component.trackColorHex, Color(0xFF1F2937))
            val fraction = when (component.binding) {
                WidgetDataBinding.BATTERY_PERCENT -> (data.batteryPercent ?: 0) / 100f
                WidgetDataBinding.RAM_USED_PERCENT -> (data.ramUsedPercent ?: 0) / 100f
                WidgetDataBinding.STORAGE_USED_PERCENT -> (data.storageUsedPercent ?: 0) / 100f
                WidgetDataBinding.CPU_USAGE_PERCENT -> (data.cpuUsagePercent ?: 0) / 100f
                else -> component.value
            }.coerceIn(0f, 1f)
            val pctLabel = when (component.binding) {
                WidgetDataBinding.BATTERY_PERCENT -> data.batteryPercent?.let { "$it%" } ?: "--"
                WidgetDataBinding.RAM_USED_PERCENT -> data.ramUsedPercent?.let { "$it% (${data.ramSummary})" } ?: "Unavailable"
                WidgetDataBinding.STORAGE_USED_PERCENT -> data.storageUsedPercent?.let { "$it%" } ?: "Unavailable"
                WidgetDataBinding.CPU_USAGE_PERCENT -> data.cpuUsagePercent?.let { "$it%" } ?: "OS Locked"
                else -> "${(fraction * 100).toInt()}%"
            }

            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = component.label.ifEmpty { "STATUS" },
                        color = mutedText,
                        fontSize = 11.sp,
                        fontFamily = OrbitronFamily,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = pctLabel,
                        color = defaultText,
                        fontSize = 11.sp,
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(component.heightDp.dp)
                        .clip(RoundedCornerShape(50))
                        .background(trackColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                            .height(component.heightDp.dp)
                            .clip(RoundedCornerShape(50))
                            .background(barColor),
                    )
                }
            }
        }

        is WidgetComponent.Icon -> {
            Icon(
                imageVector = resolveIcon(component.iconName),
                contentDescription = component.iconName,
                tint = component.tintHex?.let { parseHex(it, accent) } ?: accent,
                modifier = modifier.size(component.sizeDp.dp),
            )
        }

        is WidgetComponent.Shape -> {
            val fill = component.colorHex?.let { parseHex(it, accent) } ?: accent
            Box(
                modifier = modifier
                    .then(
                        component.widthDp?.let { Modifier.width(it.dp) }
                            ?: Modifier.fillMaxWidth()
                    )
                    .height(component.heightDp.dp)
                    .clip(RoundedCornerShape(component.cornerRadiusDp.dp))
                    .background(fill.copy(alpha = component.opacity)),
            )
        }

        is WidgetComponent.Image -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(component.cornerRadiusDp.dp))
                    .background(Color(0x22FFFFFF)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (component.uri.isBlank()) "Image Slot" else component.contentDescription.ifEmpty { "Local Image" },
                    color = mutedText,
                    fontSize = 11.sp,
                    fontFamily = RajdhaniFamily,
                )
            }
        }

        is WidgetComponent.WeatherInfo -> {
            val tint = component.accentHex?.let { parseHex(it, accent) } ?: accent
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                    Column {
                        Text(
                            text = (data.weatherTempLabel ?: "No API") +
                                (data.weatherFeelsLikeLabel?.let { " · $it" } ?: ""),
                            color = defaultText,
                            fontSize = 19.sp,
                            fontFamily = OrbitronFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (component.showCondition) {
                            val src = data.weatherSourceLabel?.let { " [$it]" } ?: ""
                            Text(
                                text = (data.weatherConditionLabel ?: "Set city or GPS in Settings") + src,
                                color = mutedText,
                                fontSize = 11.sp,
                                fontFamily = RajdhaniFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (component.showDetails && (data.weatherHumidityLabel != null || data.weatherWindLabel != null)) {
                    val details = listOfNotNull(
                        data.weatherHumidityLabel?.let { "Humidity $it" },
                        data.weatherWindLabel?.let { "Wind $it" },
                    ).joinToString(" · ")
                    Text(details, color = tint, fontSize = 11.sp, fontFamily = RajdhaniFamily, fontWeight = FontWeight.SemiBold)
                }
                if (component.showForecast && data.weatherHourlyLabel != null) {
                    Text(
                        text = data.weatherHourlyLabel.orEmpty(),
                        color = tint,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (component.showForecast && data.weatherForecastLabel != null) {
                    Text(
                        text = data.weatherForecastLabel.orEmpty(),
                        color = mutedText,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        is WidgetComponent.MusicControls -> {
            val tint = component.accentHex?.let { parseHex(it, accent) } ?: accent
            Row(
                modifier = modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    }
                    if (component.showTrackInfo) {
                        Column {
                            Text(
                                text = data.musicTitle ?: "No Active Media",
                                color = defaultText,
                                fontSize = 13.sp,
                                fontFamily = RajdhaniFamily,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = data.musicArtist ?: "Notification Listener (Optional)",
                                color = mutedText,
                                fontSize = 11.sp,
                                fontFamily = RajdhaniFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = mutedText, modifier = Modifier.size(18.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(tint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, tint = Color(0xFF05070D), modifier = Modifier.size(16.dp))
                    }
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = mutedText, modifier = Modifier.size(18.dp))
                }
            }
        }

        is WidgetComponent.CalendarInfo -> {
            val tint = component.accentHex?.let { parseHex(it, accent) } ?: accent
            Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                Column {
                    Text(
                        text = data.nextCalendarEvent ?: "No Calendar Permission",
                        color = defaultText,
                        fontSize = 14.sp,
                        fontFamily = RajdhaniFamily,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(data.timestampMillis)),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontFamily = RajdhaniFamily,
                    )
                }
            }
        }

        is WidgetComponent.Countdown -> {
            val tint = component.accentHex?.let { parseHex(it, accent) } ?: accent
            val remaining = TimeWidgetUtils.formatCountdown(component.targetIsoDate, data.timestampMillis)
            Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "${component.label.uppercase(Locale.getDefault())} · ${component.targetIsoDate}",
                    color = tint,
                    fontSize = 10.sp,
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                )
                Text(
                    text = remaining,
                    color = defaultText,
                    fontSize = 19.sp,
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        is WidgetComponent.MetricTile -> {
            val tint = component.accentHex?.let { parseHex(it, accent) } ?: accent
            val value = resolveBindingText(component.binding, data).ifEmpty { component.fallbackValue }
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f))
                    .border(1.dp, tint.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    text = component.label.uppercase(Locale.getDefault()),
                    color = tint,
                    fontSize = 9.sp,
                    fontFamily = OrbitronFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    color = defaultText,
                    fontSize = 13.sp,
                    fontFamily = RajdhaniFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        is WidgetComponent.Container -> {
            if (component.orientation == LayoutOrientation.ROW) {
                Row(
                    modifier = modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(component.spacingDp.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    component.children.forEach { child ->
                        val childMod = if (child is WidgetComponent.MetricTile || child is WidgetComponent.Countdown) {
                            Modifier.weight(1f)
                        } else Modifier
                        RenderComponent(child, spec, data, childMod)
                    }
                }
            } else {
                Column(
                    modifier = modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(component.spacingDp.dp),
                ) {
                    component.children.forEach { child -> RenderComponent(child, spec, data) }
                }
            }
        }
    }
}

private fun resolveBindingText(binding: WidgetDataBinding, data: WidgetRuntimeData): String = when (binding) {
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

private fun resolveFont(font: WidgetFontFamily): FontFamily = when (font) {
    WidgetFontFamily.ORBITRON -> OrbitronFamily
    WidgetFontFamily.RAJDHANI -> RajdhaniFamily
    WidgetFontFamily.SYSTEM_SANS -> FontFamily.SansSerif
    WidgetFontFamily.SYSTEM_MONO -> FontFamily.Monospace
}

private fun resolveIcon(name: String): ImageVector = when (name.lowercase()) {
    "bolt" -> Icons.Rounded.Bolt
    "battery" -> Icons.Rounded.BatteryFull
    "clock" -> Icons.Rounded.Schedule
    "wifi" -> Icons.Rounded.Wifi
    "cpu", "memory" -> Icons.Rounded.Memory
    "storage" -> Icons.Rounded.Storage
    "music" -> Icons.Rounded.MusicNote
    "weather" -> Icons.Rounded.Cloud
    "calendar" -> Icons.Rounded.CalendarMonth
    "shield" -> Icons.Rounded.Security
    "gaming" -> Icons.Rounded.SportsEsports
    "spark" -> Icons.Rounded.AutoAwesome
    "globe" -> Icons.Rounded.Public
    "heart" -> Icons.Rounded.Favorite
    else -> Icons.Rounded.AutoAwesome
}

private fun parseHex(hex: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)
