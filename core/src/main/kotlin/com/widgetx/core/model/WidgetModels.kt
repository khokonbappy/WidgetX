package com.widgetx.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Versioned, structured specification for a WIDGET X widget.
 * Never contains executable code. Always validated via WidgetSpecValidator before rendering.
 */
@Serializable
data class WidgetSpec(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val id: String,
    val name: String,
    val category: WidgetCategory,
    val description: String = "",
    val dimensions: WidgetDimensions = WidgetDimensions(),
    val background: BackgroundConfig = BackgroundConfig(),
    val palette: ColorPalette = ColorPalette(),
    val typography: TypographyConfig = TypographyConfig(),
    val border: BorderConfig = BorderConfig(),
    val padding: Spacing = Spacing(horizontalDp = 14, verticalDp = 12),
    val components: List<WidgetComponent> = emptyList(),
    val defaultAction: WidgetAction? = null,
    val tags: List<String> = emptyList(),
    val isBuiltIn: Boolean = false,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
enum class WidgetCategory(val displayName: String) {
    CLOCK_TIME("Clock & Time"),
    WEATHER("Weather"),
    BATTERY("Battery"),
    DEVICE_INFO("Device Info"),
    NETWORK("Network"),
    MUSIC("Music"),
    PRODUCTIVITY("Productivity"),
    FINANCE("Finance"),
    PHOTO_PERSONAL("Photo & Personal"),
    GAMING("Gaming"),
}

@Serializable
enum class WidgetSizePreset(val label: String, val columns: Int, val rows: Int) {
    SMALL("Small (2x2)", 2, 2),
    MEDIUM("Medium (4x2)", 4, 2),
    LARGE("Large (4x4)", 4, 4),
    WIDE_COMPACT("Strip (4x1)", 4, 1),
}

@Serializable
data class WidgetDimensions(
    val preset: WidgetSizePreset = WidgetSizePreset.MEDIUM,
    val columns: Int = preset.columns,
    val rows: Int = preset.rows,
    val cornerRadiusDp: Int = 22,
    val minWidthDp: Int = 110,
    val minHeightDp: Int = 110,
)

@Serializable
enum class BackgroundType {
    SOLID,
    LINEAR_GRADIENT,
    GLASSMORPHIC,
    TRANSPARENT,
}

@Serializable
data class BackgroundConfig(
    val type: BackgroundType = BackgroundType.LINEAR_GRADIENT,
    val primaryColorHex: String = "#0A0E1A",
    val secondaryColorHex: String = "#16102E",
    val opacity: Float = 0.94f,
    val gradientAngleDeg: Float = 135f,
    val glowColorHex: String? = "#00E5FF",
    val glowIntensity: Float = 0.28f,
)

@Serializable
data class ColorPalette(
    val primaryHex: String = "#00E5FF",
    val secondaryHex: String = "#8B5CF6",
    val accentHex: String = "#2979FF",
    val onSurfaceHex: String = "#F4F7FF",
    val onSurfaceMutedHex: String = "#9AA4BF",
)

@Serializable
enum class WidgetFontFamily {
    ORBITRON,
    RAJDHANI,
    SYSTEM_SANS,
    SYSTEM_MONO,
}

@Serializable
data class TypographyConfig(
    val displayFont: WidgetFontFamily = WidgetFontFamily.ORBITRON,
    val bodyFont: WidgetFontFamily = WidgetFontFamily.RAJDHANI,
    val baseSizeSp: Float = 14f,
)

@Serializable
data class BorderConfig(
    val enabled: Boolean = true,
    val colorHex: String = "#00E5FF",
    val widthDp: Float = 1.2f,
    val opacity: Float = 0.45f,
)

@Serializable
data class Spacing(
    val horizontalDp: Int = 12,
    val verticalDp: Int = 12,
)

@Serializable
enum class WidgetAlignment {
    START,
    CENTER,
    END,
}

@Serializable
enum class LayoutOrientation {
    ROW,
    COLUMN,
}

@Serializable
enum class WidgetDataBinding(val key: String, val requiresNetwork: Boolean = false) {
    NONE("none"),
    TIME_24H("system.time.24h"),
    TIME_12H("system.time.12h"),
    TIME_SECONDS("system.time.seconds"),
    DATE_FULL("system.date.full"),
    DATE_SHORT("system.date.short"),
    DAY_OF_WEEK("system.date.day"),
    BATTERY_PERCENT("system.battery.percent"),
    BATTERY_STATUS("system.battery.status"),
    BATTERY_TEMP("system.battery.temp"),
    BATTERY_HEALTH("system.battery.health"),
    BATTERY_VOLTAGE("system.battery.voltage"),
    BATTERY_PLUG_TYPE("system.battery.plug_type"),
    RAM_USED_PERCENT("system.ram.used_percent"),
    RAM_SUMMARY("system.ram.summary"),
    STORAGE_USED_PERCENT("system.storage.used_percent"),
    STORAGE_SUMMARY("system.storage.summary"),
    CPU_INFO("system.cpu.info"),
    CPU_USAGE_PERCENT("system.cpu.usage_percent"),
    SYSTEM_UPTIME("system.device.uptime"),
    DEVICE_MODEL("system.device.model"),
    ANDROID_VERSION("system.device.android_version"),
    NETWORK_TYPE("system.network.type"),
    NETWORK_STATUS("system.network.status"),
    NETWORK_DOWN_SPEED("system.network.down_speed"),
    NETWORK_UP_SPEED("system.network.up_speed"),
    WEATHER_TEMP("ext.weather.temp", requiresNetwork = true),
    WEATHER_FEELS_LIKE("ext.weather.feels_like", requiresNetwork = true),
    WEATHER_CONDITION("ext.weather.condition", requiresNetwork = true),
    WEATHER_HUMIDITY("ext.weather.humidity", requiresNetwork = true),
    WEATHER_WIND("ext.weather.wind", requiresNetwork = true),
    WEATHER_HOURLY("ext.weather.hourly", requiresNetwork = true),
    WEATHER_FORECAST("ext.weather.forecast", requiresNetwork = true),
    MUSIC_TITLE("media.track.title"),
    MUSIC_ARTIST("media.track.artist"),
    CALENDAR_NEXT_EVENT("user.calendar.next_event"),
}

@Serializable
enum class WidgetActionType {
    OPEN_APP,
    OPEN_ROUTE,
    OPEN_SYSTEM_SETTINGS,
    REFRESH_WIDGET,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREV,
}

@Serializable
data class WidgetAction(
    val type: WidgetActionType,
    val target: String = "",
)

@Serializable
sealed interface WidgetComponent {
    val id: String
    val alignment: WidgetAlignment
    val binding: WidgetDataBinding
    val action: WidgetAction?

    @Serializable
    @SerialName("text")
    data class Text(
        override val id: String,
        val text: String = "",
        val sizeSp: Float = 14f,
        val colorHex: String? = null,
        val fontFamily: WidgetFontFamily? = null,
        val bold: Boolean = false,
        val letterSpacingSp: Float = 0f,
        val maxLines: Int = 1,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("clock")
    data class Clock(
        override val id: String,
        val use24Hour: Boolean = true,
        val showSeconds: Boolean = false,
        val showDate: Boolean = true,
        val sizeSp: Float = 38f,
        val colorHex: String? = null,
        val accentHex: String? = null,
        val analog: Boolean = false,
        val timeZoneId: String? = null,
        val label: String = "",
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.TIME_24H,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("battery")
    data class BatteryIndicator(
        override val id: String,
        val circular: Boolean = false,
        val showPercentage: Boolean = true,
        val showStatus: Boolean = true,
        val colorHex: String? = null,
        val trackColorHex: String = "#1F2937",
        override val alignment: WidgetAlignment = WidgetAlignment.CENTER,
        override val binding: WidgetDataBinding = WidgetDataBinding.BATTERY_PERCENT,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("progress")
    data class ProgressBar(
        override val id: String,
        val label: String = "",
        val value: Float = 0f,
        val colorHex: String? = null,
        val trackColorHex: String = "#1F2937",
        val heightDp: Int = 8,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.RAM_USED_PERCENT,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("icon")
    data class Icon(
        override val id: String,
        val iconName: String,
        val sizeDp: Int = 22,
        val tintHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.CENTER,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("shape")
    data class Shape(
        override val id: String,
        val widthDp: Int? = null,
        val heightDp: Int = 2,
        val cornerRadiusDp: Int = 4,
        val colorHex: String? = null,
        val opacity: Float = 0.7f,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("image")
    data class Image(
        override val id: String,
        val uri: String = "",
        val cornerRadiusDp: Int = 12,
        val contentDescription: String = "",
        override val alignment: WidgetAlignment = WidgetAlignment.CENTER,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("weather")
    data class WeatherInfo(
        override val id: String,
        val showCondition: Boolean = true,
        val showDetails: Boolean = false,
        val showForecast: Boolean = false,
        val accentHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.WEATHER_TEMP,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("music")
    data class MusicControls(
        override val id: String,
        val showTrackInfo: Boolean = true,
        val accentHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.CENTER,
        override val binding: WidgetDataBinding = WidgetDataBinding.MUSIC_TITLE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("calendar")
    data class CalendarInfo(
        override val id: String,
        val accentHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.CALENDAR_NEXT_EVENT,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("countdown")
    data class Countdown(
        override val id: String,
        val label: String = "LAUNCH",
        val targetIsoDate: String = "2027-01-01",
        val accentHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("metric_tile")
    data class MetricTile(
        override val id: String,
        val label: String = "METRIC",
        val fallbackValue: String = "--",
        val accentHex: String? = null,
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent

    @Serializable
    @SerialName("container")
    data class Container(
        override val id: String,
        val orientation: LayoutOrientation = LayoutOrientation.COLUMN,
        val spacingDp: Int = 8,
        val children: List<WidgetComponent> = emptyList(),
        override val alignment: WidgetAlignment = WidgetAlignment.START,
        override val binding: WidgetDataBinding = WidgetDataBinding.NONE,
        override val action: WidgetAction? = null,
    ) : WidgetComponent
}
