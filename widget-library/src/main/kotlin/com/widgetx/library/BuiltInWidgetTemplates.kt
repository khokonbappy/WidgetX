package com.widgetx.library

import com.widgetx.core.model.BackgroundConfig
import com.widgetx.core.model.BackgroundType
import com.widgetx.core.model.BorderConfig
import com.widgetx.core.model.ColorPalette
import com.widgetx.core.model.LayoutOrientation
import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetAlignment
import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetDimensions
import com.widgetx.core.model.WidgetFontFamily
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.model.WidgetSpec

/**
 * Built-in catalog of validated WidgetSpec templates spanning all 10 required categories (A–J).
 * All dynamic values bind to real runtime data keys rather than hardcoded fake metrics.
 */
object BuiltInWidgetTemplates {

    val all: List<WidgetSpec> get() = coreTemplates + CyberpunkPackTemplates.all

    private val coreTemplates: List<WidgetSpec> = listOf(
        // A. Clock & Time
        WidgetSpec(
            id = "tpl_neon_clock",
            name = "Neon Pulse Clock",
            category = WidgetCategory.CLOCK_TIME,
            description = "Electric blue digital clock with live date and cyber accent rule.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#060B18",
                secondaryColorHex = "#12102C",
                glowColorHex = "#00E5FF",
                glowIntensity = 0.35f,
            ),
            palette = ColorPalette(
                primaryHex = "#00E5FF",
                secondaryHex = "#8B5CF6",
                accentHex = "#2979FF",
            ),
            border = BorderConfig(true, "#00E5FF", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Container(
                    id = "c_hdr",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 6,
                    children = listOf(
                        WidgetComponent.Icon(id = "i_clk", iconName = "clock", sizeDp = 16, tintHex = "#00E5FF"),
                        WidgetComponent.Text(
                            id = "t_lbl",
                            text = "LOCAL TIME",
                            sizeSp = 11f,
                            colorHex = "#00E5FF",
                            fontFamily = WidgetFontFamily.ORBITRON,
                            bold = true,
                            letterSpacingSp = 1.6f,
                        ),
                    ),
                ),
                WidgetComponent.Clock(
                    id = "clk_main",
                    use24Hour = true,
                    showDate = true,
                    sizeSp = 40f,
                    colorHex = "#F4F7FF",
                    accentHex = "#00E5FF",
                ),
                WidgetComponent.Shape(id = "bar_acc", heightDp = 2, colorHex = "#8B5CF6", opacity = 0.85f),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "explore"),
            tags = listOf("clock", "neon", "cyberpunk", "digital"),
            isBuiltIn = true,
        ),

        // B. Weather
        WidgetSpec(
            id = "tpl_glass_weather",
            name = "Prism Weather",
            category = WidgetCategory.WEATHER,
            description = "Glassmorphic weather card bound to live API feed (shows unconfigured state offline).",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 22),
            background = BackgroundConfig(
                type = BackgroundType.GLASSMORPHIC,
                primaryColorHex = "#0C1324",
                secondaryColorHex = "#1A1438",
                opacity = 0.88f,
                glowColorHex = "#2979FF",
                glowIntensity = 0.25f,
            ),
            palette = ColorPalette(primaryHex = "#38BDF8", secondaryHex = "#A78BFA"),
            border = BorderConfig(true, "#38BDF8", 1.1f, 0.4f),
            components = listOf(
                WidgetComponent.Text(
                    id = "t_w_hdr",
                    text = "WEATHER",
                    sizeSp = 10f,
                    colorHex = "#38BDF8",
                    fontFamily = WidgetFontFamily.ORBITRON,
                    letterSpacingSp = 1.5f,
                ),
                WidgetComponent.WeatherInfo(id = "w_info", showCondition = true, accentHex = "#38BDF8"),
            ),
            tags = listOf("weather", "glass", "minimal"),
            isBuiltIn = true,
        ),

        // C. Battery
        WidgetSpec(
            id = "tpl_cyber_battery",
            name = "Core Power Cell",
            category = WidgetCategory.BATTERY,
            description = "Real-time battery level, charging state, and neon meter bar.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 20),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#0A0716",
                secondaryColorHex = "#1B0E36",
                glowColorHex = "#A855F7",
                glowIntensity = 0.32f,
            ),
            palette = ColorPalette(primaryHex = "#A855F7", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#A855F7", 1.2f, 0.5f),
            components = listOf(
                WidgetComponent.BatteryIndicator(
                    id = "bat_main",
                    circular = false,
                    showPercentage = true,
                    showStatus = true,
                    colorHex = "#A855F7",
                    trackColorHex = "#231942",
                ),
                WidgetComponent.ProgressBar(
                    id = "bat_meter",
                    label = "POWER MATRIX",
                    colorHex = "#00E5FF",
                    trackColorHex = "#1E1B3A",
                    heightDp = 9,
                    binding = WidgetDataBinding.BATTERY_PERCENT,
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "battery"),
            tags = listOf("battery", "purple", "power", "cyberpunk"),
            isBuiltIn = true,
        ),

        // D. Device Info
        WidgetSpec(
            id = "tpl_sys_hud",
            name = "System Telemetry HUD",
            category = WidgetCategory.DEVICE_INFO,
            description = "Live RAM and storage telemetry pulled from Android ActivityManager & StatFs.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 20),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#060D14",
                secondaryColorHex = "#0C1E2E",
                glowColorHex = "#00E5FF",
                glowIntensity = 0.25f,
            ),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#10B981"),
            border = BorderConfig(true, "#00E5FF", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.Text(
                    id = "t_sys_title",
                    text = "DEVICE TELEMETRY",
                    sizeSp = 10f,
                    colorHex = "#00E5FF",
                    fontFamily = WidgetFontFamily.ORBITRON,
                    letterSpacingSp = 1.4f,
                ),
                WidgetComponent.ProgressBar(
                    id = "p_ram",
                    label = "RAM",
                    colorHex = "#00E5FF",
                    binding = WidgetDataBinding.RAM_USED_PERCENT,
                ),
                WidgetComponent.ProgressBar(
                    id = "p_storage",
                    label = "STORAGE",
                    colorHex = "#8B5CF6",
                    binding = WidgetDataBinding.STORAGE_USED_PERCENT,
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "device_info"),
            tags = listOf("device", "ram", "storage", "hud"),
            isBuiltIn = true,
        ),

        // E. Network
        WidgetSpec(
            id = "tpl_net_beacon",
            name = "NetLink Status",
            category = WidgetCategory.NETWORK,
            description = "Live connectivity type and link status from ConnectivityManager.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 20),
            background = BackgroundConfig(primaryColorHex = "#07111A", secondaryColorHex = "#102133"),
            palette = ColorPalette(primaryHex = "#22D3EE", secondaryHex = "#2979FF"),
            border = BorderConfig(true, "#22D3EE", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.Icon(id = "i_wifi", iconName = "wifi", sizeDp = 22, tintHex = "#22D3EE", alignment = WidgetAlignment.START),
                WidgetComponent.Text(
                    id = "t_net_type",
                    sizeSp = 18f,
                    bold = true,
                    fontFamily = WidgetFontFamily.ORBITRON,
                    binding = WidgetDataBinding.NETWORK_TYPE,
                ),
                WidgetComponent.Text(
                    id = "t_net_state",
                    sizeSp = 12f,
                    colorHex = "#9AA4BF",
                    binding = WidgetDataBinding.NETWORK_STATUS,
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "wifi"),
            tags = listOf("network", "wifi", "status"),
            isBuiltIn = true,
        ),

        // F. Music
        WidgetSpec(
            id = "tpl_music_deck",
            name = "CyberDeck Player",
            category = WidgetCategory.MUSIC,
            description = "Compact media controls designed for Android media session binding.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#10081E", secondaryColorHex = "#1F0D3A", glowColorHex = "#EC4899"),
            palette = ColorPalette(primaryHex = "#EC4899", secondaryHex = "#8B5CF6"),
            border = BorderConfig(true, "#EC4899", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.MusicControls(id = "m_ctrl", showTrackInfo = true, accentHex = "#EC4899"),
            ),
            tags = listOf("music", "player", "media", "neon"),
            isBuiltIn = true,
        ),

        // G. Productivity
        WidgetSpec(
            id = "tpl_focus_cal",
            name = "Agenda Pulse",
            category = WidgetCategory.PRODUCTIVITY,
            description = "Next event summary slot ready for calendar provider integration.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 20),
            background = BackgroundConfig(primaryColorHex = "#0B1020", secondaryColorHex = "#161B33"),
            palette = ColorPalette(primaryHex = "#60A5FA", secondaryHex = "#818CF8"),
            border = BorderConfig(true, "#60A5FA", 1.0f, 0.4f),
            components = listOf(
                WidgetComponent.CalendarInfo(id = "cal_main", accentHex = "#60A5FA"),
            ),
            tags = listOf("calendar", "productivity", "focus"),
            isBuiltIn = true,
        ),

        // H. Finance
        WidgetSpec(
            id = "tpl_market_ticker",
            name = "Market Pulse",
            category = WidgetCategory.FINANCE,
            description = "Configurable FX, crypto, or stock ticker shell awaiting API source.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 20),
            background = BackgroundConfig(primaryColorHex = "#071412", secondaryColorHex = "#0D2420"),
            palette = ColorPalette(primaryHex = "#10B981", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#10B981", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.Text(
                    id = "t_fin_hdr",
                    text = "MARKET FEED",
                    sizeSp = 10f,
                    colorHex = "#10B981",
                    fontFamily = WidgetFontFamily.ORBITRON,
                ),
                WidgetComponent.Text(
                    id = "t_fin_state",
                    text = "Connect API in Phase 6",
                    sizeSp = 13f,
                    colorHex = "#9AA4BF",
                    maxLines = 2,
                ),
            ),
            tags = listOf("finance", "crypto", "stocks"),
            isBuiltIn = true,
        ),

        // I. Photo & Personalization
        WidgetSpec(
            id = "tpl_cyber_quote",
            name = "Motto Frame",
            category = WidgetCategory.PHOTO_PERSONAL,
            description = "Custom text or inspirational banner with crisp border glow.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#120B1F", secondaryColorHex = "#201336"),
            palette = ColorPalette(primaryHex = "#C084FC", secondaryHex = "#38BDF8"),
            border = BorderConfig(true, "#C084FC", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.Icon(id = "i_spark", iconName = "spark", sizeDp = 18, tintHex = "#C084FC", alignment = WidgetAlignment.START),
                WidgetComponent.Text(
                    id = "t_quote",
                    text = "BUILD BEYOND DEFAULT.",
                    sizeSp = 15f,
                    bold = true,
                    fontFamily = WidgetFontFamily.ORBITRON,
                    maxLines = 2,
                ),
            ),
            tags = listOf("quote", "personal", "frame"),
            isBuiltIn = true,
        ),

        // J. Gaming
        WidgetSpec(
            id = "tpl_gaming_deck",
            name = "Apex Rig Dashboard",
            category = WidgetCategory.GAMING,
            description = "Combined live clock, battery, and RAM HUD styled for gaming launchers.",
            dimensions = WidgetDimensions(WidgetSizePreset.LARGE, cornerRadiusDp = 24),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#050712",
                secondaryColorHex = "#180B2E",
                glowColorHex = "#00E5FF",
                glowIntensity = 0.4f,
            ),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#A855F7", accentHex = "#2979FF"),
            border = BorderConfig(true, "#00E5FF", 1.5f, 0.6f),
            components = listOf(
                WidgetComponent.Clock(id = "g_clk", use24Hour = true, showDate = true, sizeSp = 36f, colorHex = "#F4F7FF", accentHex = "#00E5FF"),
                WidgetComponent.Shape(id = "g_div", heightDp = 2, colorHex = "#00E5FF", opacity = 0.6f),
                WidgetComponent.ProgressBar(id = "g_bat", label = "CELL", colorHex = "#A855F7", binding = WidgetDataBinding.BATTERY_PERCENT),
                WidgetComponent.ProgressBar(id = "g_ram", label = "MEM", colorHex = "#00E5FF", binding = WidgetDataBinding.RAM_USED_PERCENT),
                WidgetComponent.ProgressBar(id = "g_disk", label = "DISK", colorHex = "#2979FF", binding = WidgetDataBinding.STORAGE_USED_PERCENT),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
            tags = listOf("gaming", "dashboard", "cyberpunk", "hud"),
            isBuiltIn = true,
        ),
    )

    fun byCategory(category: WidgetCategory?): List<WidgetSpec> =
        if (category == null) all else all.filter { it.category == category }

    fun search(query: String, category: WidgetCategory? = null): List<WidgetSpec> {
        val base = byCategory(category)
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        return base.filter { spec ->
            spec.name.lowercase().contains(trimmed) ||
                spec.description.lowercase().contains(trimmed) ||
                spec.category.displayName.lowercase().contains(trimmed) ||
                spec.tags.any { it.contains(trimmed) }
        }
    }
}
