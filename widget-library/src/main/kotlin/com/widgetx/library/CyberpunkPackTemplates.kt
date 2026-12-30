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
 * 16 uncommon Cyberpunk, futuristic HUD, and gaming-style customizable widget templates
 * covering Battery Health/Temp, Live Weather/Humidity/Forecast, World Clock/Date/Countdown,
 * Device Monitoring (RAM/Storage/CPU/Network Speed/Uptime), and Synthwave Gaming HUDs.
 */
object CyberpunkPackTemplates {

    val all: List<WidgetSpec> = listOf(
        // --- BATTERY & THERMAL (3) ---
        WidgetSpec(
            id = "tpl_thermal_reactor",
            name = "Thermal Reactor Cell",
            category = WidgetCategory.BATTERY,
            description = "Battery temperature, health, voltage, plug source, and neon charge meter.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#0E060F",
                secondaryColorHex = "#240A26",
                glowColorHex = "#F43F5E",
                glowIntensity = 0.36f,
            ),
            palette = ColorPalette(primaryHex = "#F43F5E", secondaryHex = "#A855F7", accentHex = "#00E5FF"),
            border = BorderConfig(true, "#F43F5E", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.BatteryIndicator(
                    id = "tr_bat",
                    showPercentage = true,
                    showStatus = true,
                    colorHex = "#F43F5E",
                    trackColorHex = "#2A1228",
                ),
                WidgetComponent.Container(
                    id = "tr_row",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("tr_temp", "TEMP", "--°C", "#F59E0B", binding = WidgetDataBinding.BATTERY_TEMP),
                        WidgetComponent.MetricTile("tr_hp", "HEALTH", "Unknown", "#10B981", binding = WidgetDataBinding.BATTERY_HEALTH),
                        WidgetComponent.MetricTile("tr_volt", "VOLT", "--V", "#00E5FF", binding = WidgetDataBinding.BATTERY_VOLTAGE),
                    ),
                ),
                WidgetComponent.ProgressBar("tr_bar", "CORE CHARGE", colorHex = "#F43F5E", trackColorHex = "#261224", heightDp = 8, binding = WidgetDataBinding.BATTERY_PERCENT),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "battery"),
            tags = listOf("battery", "temperature", "health", "voltage", "thermal", "cyberpunk"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_volt_gauge",
            name = "Overclock Voltage Pod",
            category = WidgetCategory.BATTERY,
            description = "Compact pod displaying charge level, plug type, health, and cell voltage.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#060F12", secondaryColorHex = "#112824", glowColorHex = "#10B981"),
            palette = ColorPalette(primaryHex = "#10B981", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#10B981", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Text("vg_hdr", "CELL DIAGNOSTIC", 10f, "#10B981", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.2f),
                WidgetComponent.BatteryIndicator("vg_bat", showPercentage = true, showStatus = false, colorHex = "#10B981"),
                WidgetComponent.MetricTile("vg_plug", "INPUT", "Battery", "#00E5FF", binding = WidgetDataBinding.BATTERY_PLUG_TYPE),
                WidgetComponent.MetricTile("vg_hp", "HEALTH", "Unknown", "#A78BFA", binding = WidgetDataBinding.BATTERY_HEALTH),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "battery"),
            tags = listOf("battery", "voltage", "charging", "compact"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_charge_telemetry",
            name = "HyperCharge Strip",
            category = WidgetCategory.BATTERY,
            description = "Sleek 4×1 horizontal charging bar with live level and thermal readout.",
            dimensions = WidgetDimensions(WidgetSizePreset.WIDE_COMPACT, cornerRadiusDp = 18),
            background = BackgroundConfig(primaryColorHex = "#09071A", secondaryColorHex = "#1A1240"),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#A855F7"),
            border = BorderConfig(true, "#00E5FF", 1.2f, 0.5f),
            padding = com.widgetx.core.model.Spacing(14, 10),
            components = listOf(
                WidgetComponent.Container(
                    id = "hc_row",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 10,
                    children = listOf(
                        WidgetComponent.Icon("hc_ico", "bolt", 18, "#00E5FF"),
                        WidgetComponent.Text("hc_pct", sizeSp = 18f, bold = true, fontFamily = WidgetFontFamily.ORBITRON, binding = WidgetDataBinding.BATTERY_PERCENT),
                        WidgetComponent.Text("hc_tmp", sizeSp = 12f, colorHex = "#F59E0B", binding = WidgetDataBinding.BATTERY_TEMP),
                        WidgetComponent.Text("hc_st", sizeSp = 12f, colorHex = "#9AA4BF", binding = WidgetDataBinding.BATTERY_STATUS),
                    ),
                ),
                WidgetComponent.ProgressBar("hc_bar", "POWER", colorHex = "#A855F7", heightDp = 6, binding = WidgetDataBinding.BATTERY_PERCENT),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "battery"),
            tags = listOf("battery", "strip", "charging", "temp", "minimal"),
            isBuiltIn = true,
        ),

        // --- WEATHER, HUMIDITY & FORECAST (3) ---
        WidgetSpec(
            id = "tpl_storm_radar",
            name = "Storm Radar HUD",
            category = WidgetCategory.WEATHER,
            description = "Live Open-Meteo temperature, condition, humidity, and wind speed telemetry.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(
                type = BackgroundType.GLASSMORPHIC,
                primaryColorHex = "#06101E",
                secondaryColorHex = "#0E1D3B",
                opacity = 0.9f,
                glowColorHex = "#38BDF8",
            ),
            palette = ColorPalette(primaryHex = "#38BDF8", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#38BDF8", 1.2f, 0.55f),
            components = listOf(
                WidgetComponent.Text("sr_hdr", "ATMOS RADAR", 10f, "#38BDF8", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.4f),
                WidgetComponent.WeatherInfo("sr_info", showCondition = true, showDetails = true, showForecast = false, accentHex = "#38BDF8"),
                WidgetComponent.Container(
                    id = "sr_tiles",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("sr_hum", "HUMIDITY", "--", "#38BDF8", binding = WidgetDataBinding.WEATHER_HUMIDITY),
                        WidgetComponent.MetricTile("sr_wind", "WIND", "--", "#22D3EE", binding = WidgetDataBinding.WEATHER_WIND),
                    ),
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "settings"),
            tags = listOf("weather", "humidity", "wind", "radar", "live"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_forecast_matrix",
            name = "7-Day Forecast Matrix",
            category = WidgetCategory.WEATHER,
            description = "Full live weather HUD with feels-like, humidity, wind, hourly, and 7-day forecast (Open-Meteo + wttr.in fallback).",
            dimensions = WidgetDimensions(WidgetSizePreset.LARGE, cornerRadiusDp = 24),
            background = BackgroundConfig(primaryColorHex = "#040A18", secondaryColorHex = "#101633", glowColorHex = "#38BDF8"),
            palette = ColorPalette(primaryHex = "#38BDF8", secondaryHex = "#818CF8"),
            border = BorderConfig(true, "#38BDF8", 1.4f, 0.55f),
            components = listOf(
                WidgetComponent.Text("fm_hdr", "FORECAST MATRIX // 7D", 11f, "#38BDF8", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.6f),
                WidgetComponent.WeatherInfo("fm_now", showCondition = true, showDetails = true, showForecast = false, accentHex = "#00E5FF"),
                WidgetComponent.Shape("fm_div", heightDp = 2, colorHex = "#38BDF8", opacity = 0.5f),
                WidgetComponent.Text("fm_hlbl", "NEXT HOURS", 10f, "#00E5FF", WidgetFontFamily.ORBITRON, letterSpacingSp = 1.1f),
                WidgetComponent.Text("fm_hval", sizeSp = 12f, colorHex = "#38BDF8", fontFamily = WidgetFontFamily.SYSTEM_MONO, maxLines = 1, binding = WidgetDataBinding.WEATHER_HOURLY),
                WidgetComponent.Text("fm_flbl", "7-DAY HIGH / LOW", 10f, "#818CF8", WidgetFontFamily.ORBITRON, letterSpacingSp = 1.1f),
                WidgetComponent.Text("fm_fval", sizeSp = 12f, colorHex = "#F4F7FF", fontFamily = WidgetFontFamily.SYSTEM_MONO, maxLines = 2, binding = WidgetDataBinding.WEATHER_FORECAST),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "settings"),
            tags = listOf("weather", "forecast", "7day", "hourly", "feels-like", "humidity", "wind", "hud"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_hourly_pulse",
            name = "Hourly Weather Pulse",
            category = WidgetCategory.WEATHER,
            description = "Neon Cyberpunk medium widget showing live temp, feels-like, and next-hours forecast strip.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#050B1C",
                secondaryColorHex = "#121034",
                glowColorHex = "#00E5FF",
                glowIntensity = 0.35f,
            ),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#A78BFA"),
            border = BorderConfig(true, "#00E5FF", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.WeatherInfo("hp_now", showCondition = true, showDetails = false, showForecast = false, accentHex = "#00E5FF"),
                WidgetComponent.Shape("hp_div", heightDp = 1, colorHex = "#00E5FF", opacity = 0.4f),
                WidgetComponent.Text("hp_hval", sizeSp = 12f, colorHex = "#00E5FF", fontFamily = WidgetFontFamily.SYSTEM_MONO, maxLines = 1, binding = WidgetDataBinding.WEATHER_HOURLY),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "settings"),
            tags = listOf("weather", "hourly", "feels-like", "cyberpunk", "neon"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_atmo_compact",
            name = "Atmo Pulse",
            category = WidgetCategory.WEATHER,
            description = "Ultra-clean translucent micro-card showing live temp and humidity.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 22),
            background = BackgroundConfig(type = BackgroundType.GLASSMORPHIC, primaryColorHex = "#081224", secondaryColorHex = "#162040", opacity = 0.84f),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#A78BFA"),
            border = BorderConfig(true, "#00E5FF", 1.1f, 0.45f),
            components = listOf(
                WidgetComponent.Icon("ap_ico", "weather", 18, "#00E5FF", alignment = WidgetAlignment.START),
                WidgetComponent.WeatherInfo("ap_w", showCondition = true, showDetails = false, accentHex = "#00E5FF"),
                WidgetComponent.MetricTile("ap_h", "HUMIDITY", "--", "#A78BFA", binding = WidgetDataBinding.WEATHER_HUMIDITY),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "settings"),
            tags = listOf("weather", "minimal", "glass", "humidity"),
            isBuiltIn = true,
        ),

        // --- CLOCK, WORLD CLOCK, DATE & COUNTDOWN (4) ---
        WidgetSpec(
            id = "tpl_world_triad",
            name = "Global Ops World Clock",
            category = WidgetCategory.CLOCK_TIME,
            description = "Simultaneous live world clocks for Dhaka, London, Tokyo, and New York.",
            dimensions = WidgetDimensions(WidgetSizePreset.LARGE, cornerRadiusDp = 24),
            background = BackgroundConfig(primaryColorHex = "#050712", secondaryColorHex = "#110B28", glowColorHex = "#00E5FF"),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#C084FC"),
            border = BorderConfig(true, "#00E5FF", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Text("wt_hdr", "GLOBAL OPS TIME", 11f, "#00E5FF", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.6f),
                WidgetComponent.Clock("wt_dac", use24Hour = true, showDate = false, sizeSp = 24f, accentHex = "#00E5FF", timeZoneId = "Asia/Dhaka", label = "DHAKA"),
                WidgetComponent.Shape("wt_d1", heightDp = 1, colorHex = "#00E5FF", opacity = 0.25f),
                WidgetComponent.Clock("wt_lon", use24Hour = true, showDate = false, sizeSp = 22f, accentHex = "#38BDF8", timeZoneId = "Europe/London", label = "LONDON"),
                WidgetComponent.Clock("wt_tyo", use24Hour = true, showDate = false, sizeSp = 22f, accentHex = "#C084FC", timeZoneId = "Asia/Tokyo", label = "TOKYO"),
                WidgetComponent.Clock("wt_nyc", use24Hour = true, showDate = false, sizeSp = 22f, accentHex = "#EC4899", timeZoneId = "America/New_York", label = "NEW YORK"),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "date"),
            tags = listOf("clock", "world", "timezone", "dhaka", "tokyo", "london"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_dual_horizon",
            name = "Dual-Zone Chronos",
            category = WidgetCategory.CLOCK_TIME,
            description = "Side-by-side local time and UTC/Tokyo mission clock with neon divider.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#060814", secondaryColorHex = "#1A0D33", glowColorHex = "#8B5CF6"),
            palette = ColorPalette(primaryHex = "#8B5CF6", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#8B5CF6", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Clock("dh_loc", use24Hour = true, showDate = true, sizeSp = 30f, accentHex = "#00E5FF", label = "LOCAL"),
                WidgetComponent.Shape("dh_div", heightDp = 1, colorHex = "#8B5CF6", opacity = 0.55f),
                WidgetComponent.Clock("dh_utc", use24Hour = true, showDate = false, sizeSp = 20f, accentHex = "#C084FC", timeZoneId = "UTC", label = "UTC"),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "date"),
            tags = listOf("clock", "world", "utc", "dual", "cyberpunk"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_neo_date_blade",
            name = "NeoDate Blade",
            category = WidgetCategory.CLOCK_TIME,
            description = "Minimal futuristic 4×1 horizontal date and weekday blade.",
            dimensions = WidgetDimensions(WidgetSizePreset.WIDE_COMPACT, cornerRadiusDp = 16),
            background = BackgroundConfig(primaryColorHex = "#07090F", secondaryColorHex = "#15192B"),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#F4F7FF"),
            border = BorderConfig(true, "#00E5FF", 1.1f, 0.48f),
            padding = com.widgetx.core.model.Spacing(14, 10),
            components = listOf(
                WidgetComponent.Text("nd_day", sizeSp = 12f, colorHex = "#00E5FF", fontFamily = WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.6f, binding = WidgetDataBinding.DAY_OF_WEEK),
                WidgetComponent.Text("nd_date", sizeSp = 20f, colorHex = "#F4F7FF", fontFamily = WidgetFontFamily.ORBITRON, bold = true, binding = WidgetDataBinding.DATE_FULL),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "date"),
            tags = listOf("date", "strip", "minimal", "orbitron"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_event_countdown",
            name = "Launch Countdown",
            category = WidgetCategory.PRODUCTIVITY,
            description = "Real countdown timer to any YYYY-MM-DD target date (editable in Visual Builder).",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#120616", secondaryColorHex = "#240B2E", glowColorHex = "#EC4899"),
            palette = ColorPalette(primaryHex = "#EC4899", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#EC4899", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Icon("ec_ico", "spark", 18, "#EC4899", alignment = WidgetAlignment.START),
                WidgetComponent.Countdown("ec_cd", label = "NEXT YEAR 2027", targetIsoDate = "2027-01-01", accentHex = "#EC4899"),
                WidgetComponent.Shape("ec_div", heightDp = 2, colorHex = "#00E5FF", opacity = 0.55f),
                WidgetComponent.Text("ec_hint", "Customize target date in Builder", 11f, "#9AA4BF"),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "create"),
            tags = listOf("countdown", "timer", "date", "event", "neon"),
            isBuiltIn = true,
        ),

        // --- DEVICE MONITORING & NETWORK (3) ---
        WidgetSpec(
            id = "tpl_cpu_core_deck",
            name = "SilicoCore Monitor",
            category = WidgetCategory.DEVICE_INFO,
            description = "Hardware telemetry: CPU cores/ABI, load (if OS permits), RAM, storage, and uptime.",
            dimensions = WidgetDimensions(WidgetSizePreset.LARGE, cornerRadiusDp = 24),
            background = BackgroundConfig(primaryColorHex = "#040D14", secondaryColorHex = "#0A1E2E", glowColorHex = "#00E5FF"),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#10B981"),
            border = BorderConfig(true, "#00E5FF", 1.4f, 0.55f),
            components = listOf(
                WidgetComponent.Text("cc_hdr", "SILICOCORE TELEMETRY", 11f, "#00E5FF", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.4f),
                WidgetComponent.MetricTile("cc_cpu", "PROCESSOR", "Unknown", "#00E5FF", binding = WidgetDataBinding.CPU_INFO),
                WidgetComponent.Container(
                    id = "cc_row",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("cc_load", "CPU LOAD", "OS Locked", "#F59E0B", binding = WidgetDataBinding.CPU_USAGE_PERCENT),
                        WidgetComponent.MetricTile("cc_up", "UPTIME", "--", "#10B981", binding = WidgetDataBinding.SYSTEM_UPTIME),
                    ),
                ),
                WidgetComponent.ProgressBar("cc_ram", "MEMORY", colorHex = "#00E5FF", binding = WidgetDataBinding.RAM_USED_PERCENT),
                WidgetComponent.ProgressBar("cc_dsk", "STORAGE", colorHex = "#8B5CF6", binding = WidgetDataBinding.STORAGE_USED_PERCENT),
                WidgetComponent.Text("cc_os", sizeSp = 11f, colorHex = "#9AA4BF", binding = WidgetDataBinding.ANDROID_VERSION),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "device_info"),
            tags = listOf("cpu", "ram", "storage", "uptime", "device", "monitor"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_net_velocity",
            name = "NetVelocity Meter",
            category = WidgetCategory.NETWORK,
            description = "Live connectivity type plus real TrafficStats RX/TX throughput speed readout.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 22),
            background = BackgroundConfig(primaryColorHex = "#040E1A", secondaryColorHex = "#0B2438", glowColorHex = "#22D3EE"),
            palette = ColorPalette(primaryHex = "#22D3EE", secondaryHex = "#10B981"),
            border = BorderConfig(true, "#22D3EE", 1.3f, 0.55f),
            components = listOf(
                WidgetComponent.Container(
                    id = "nv_hdr",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.Icon("nv_ico", "wifi", 18, "#22D3EE"),
                        WidgetComponent.Text("nv_type", sizeSp = 16f, bold = true, fontFamily = WidgetFontFamily.ORBITRON, binding = WidgetDataBinding.NETWORK_TYPE),
                    ),
                ),
                WidgetComponent.Container(
                    id = "nv_speeds",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("nv_dn", "DOWN", "Sampling…", "#10B981", binding = WidgetDataBinding.NETWORK_DOWN_SPEED),
                        WidgetComponent.MetricTile("nv_up", "UP", "Sampling…", "#38BDF8", binding = WidgetDataBinding.NETWORK_UP_SPEED),
                    ),
                ),
                WidgetComponent.Text("nv_st", sizeSp = 11f, colorHex = "#9AA4BF", binding = WidgetDataBinding.NETWORK_STATUS),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "wifi"),
            tags = listOf("network", "speed", "wifi", "throughput", "hud"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_ram_cryo",
            name = "CryoMem Gauge",
            category = WidgetCategory.DEVICE_INFO,
            description = "Compact memory, storage, and uptime monitor pod.",
            dimensions = WidgetDimensions(WidgetSizePreset.SMALL, cornerRadiusDp = 20),
            background = BackgroundConfig(primaryColorHex = "#070B19", secondaryColorHex = "#121C3A"),
            palette = ColorPalette(primaryHex = "#60A5FA", secondaryHex = "#A855F7"),
            border = BorderConfig(true, "#60A5FA", 1.2f, 0.5f),
            components = listOf(
                WidgetComponent.Text("rm_hdr", "CRYOMEM", 10f, "#60A5FA", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.4f),
                WidgetComponent.ProgressBar("rm_bar", "RAM", colorHex = "#60A5FA", binding = WidgetDataBinding.RAM_USED_PERCENT),
                WidgetComponent.ProgressBar("rm_stk", "DISK", colorHex = "#A855F7", binding = WidgetDataBinding.STORAGE_USED_PERCENT),
                WidgetComponent.MetricTile("rm_up", "UPTIME", "--", "#38BDF8", binding = WidgetDataBinding.SYSTEM_UPTIME),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_SYSTEM_SETTINGS, "device_info"),
            tags = listOf("ram", "storage", "uptime", "compact"),
            isBuiltIn = true,
        ),

        // --- UNCOMMON CYBERPUNK, FUTURISTIC HUD & GAMING (3) ---
        WidgetSpec(
            id = "tpl_netrunner_hud",
            name = "Netrunner Command HUD",
            category = WidgetCategory.GAMING,
            description = "Flagship cyber-deck dashboard combining Clock, Weather, Battery Temp, RAM, and Net Speed.",
            dimensions = WidgetDimensions(WidgetSizePreset.LARGE, cornerRadiusDp = 24),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#05060F",
                secondaryColorHex = "#1D082D",
                glowColorHex = "#00E5FF",
                glowIntensity = 0.45f,
            ),
            palette = ColorPalette(primaryHex = "#00E5FF", secondaryHex = "#EC4899", accentHex = "#A855F7"),
            border = BorderConfig(true, "#00E5FF", 1.5f, 0.65f),
            components = listOf(
                WidgetComponent.Text("nh_tag", "NETRUNNER // OS HUD", 10f, "#EC4899", WidgetFontFamily.ORBITRON, bold = true, letterSpacingSp = 1.8f),
                WidgetComponent.Clock("nh_clk", use24Hour = true, showDate = true, sizeSp = 34f, accentHex = "#00E5FF"),
                WidgetComponent.Shape("nh_div", heightDp = 2, colorHex = "#EC4899", opacity = 0.65f),
                WidgetComponent.Container(
                    id = "nh_row1",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("nh_tmp", "CELL TEMP", "--°C", "#F59E0B", binding = WidgetDataBinding.BATTERY_TEMP),
                        WidgetComponent.MetricTile("nh_wx", "WEATHER", "No API", "#38BDF8", binding = WidgetDataBinding.WEATHER_TEMP),
                    ),
                ),
                WidgetComponent.Container(
                    id = "nh_row2",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("nh_dn", "NET RX", "Sampling…", "#10B981", binding = WidgetDataBinding.NETWORK_DOWN_SPEED),
                        WidgetComponent.MetricTile("nh_up", "UPTIME", "--", "#A855F7", binding = WidgetDataBinding.SYSTEM_UPTIME),
                    ),
                ),
                WidgetComponent.ProgressBar("nh_bat", "PWR", colorHex = "#EC4899", binding = WidgetDataBinding.BATTERY_PERCENT),
                WidgetComponent.ProgressBar("nh_ram", "MEM", colorHex = "#00E5FF", binding = WidgetDataBinding.RAM_USED_PERCENT),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
            tags = listOf("cyberpunk", "gaming", "hud", "netrunner", "dashboard", "flagship"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_esports_deck",
            name = "Esports Rig Strip",
            category = WidgetCategory.GAMING,
            description = "High-contrast 4×1 gaming HUD strip with time, power, memory, and link type.",
            dimensions = WidgetDimensions(WidgetSizePreset.WIDE_COMPACT, cornerRadiusDp = 18),
            background = BackgroundConfig(primaryColorHex = "#06060D", secondaryColorHex = "#1A0A26", glowColorHex = "#F43F5E"),
            palette = ColorPalette(primaryHex = "#F43F5E", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#F43F5E", 1.3f, 0.55f),
            padding = com.widgetx.core.model.Spacing(12, 10),
            components = listOf(
                WidgetComponent.Container(
                    id = "ed_row",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("ed_t", "TIME", "--:--", "#00E5FF", binding = WidgetDataBinding.TIME_24H),
                        WidgetComponent.MetricTile("ed_b", "BAT", "--%", "#F43F5E", binding = WidgetDataBinding.BATTERY_PERCENT),
                        WidgetComponent.MetricTile("ed_r", "RAM", "--%", "#A855F7", binding = WidgetDataBinding.RAM_USED_PERCENT),
                        WidgetComponent.MetricTile("ed_n", "LINK", "Off", "#10B981", binding = WidgetDataBinding.NETWORK_TYPE),
                    ),
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
            tags = listOf("gaming", "esports", "strip", "hud", "compact"),
            isBuiltIn = true,
        ),

        WidgetSpec(
            id = "tpl_cyber_synth_wave",
            name = "Synthwave Overdrive",
            category = WidgetCategory.GAMING,
            description = "Neon magenta/cyan retro-futuristic clock paired with weather temp and countdown.",
            dimensions = WidgetDimensions(WidgetSizePreset.MEDIUM, cornerRadiusDp = 24),
            background = BackgroundConfig(
                type = BackgroundType.LINEAR_GRADIENT,
                primaryColorHex = "#14041F",
                secondaryColorHex = "#0A1B3D",
                glowColorHex = "#EC4899",
                glowIntensity = 0.4f,
            ),
            palette = ColorPalette(primaryHex = "#EC4899", secondaryHex = "#00E5FF"),
            border = BorderConfig(true, "#EC4899", 1.4f, 0.6f),
            components = listOf(
                WidgetComponent.Clock("sw_clk", use24Hour = true, showDate = true, sizeSp = 32f, colorHex = "#F4F7FF", accentHex = "#00E5FF"),
                WidgetComponent.Shape("sw_bar", heightDp = 2, colorHex = "#EC4899", opacity = 0.8f),
                WidgetComponent.Container(
                    id = "sw_row",
                    orientation = LayoutOrientation.ROW,
                    spacingDp = 8,
                    children = listOf(
                        WidgetComponent.MetricTile("sw_wx", "TEMP", "No API", "#00E5FF", binding = WidgetDataBinding.WEATHER_TEMP),
                        WidgetComponent.Countdown("sw_cd", "2027", "2027-01-01", "#EC4899"),
                    ),
                ),
            ),
            defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "explore"),
            tags = listOf("synthwave", "gaming", "neon", "clock", "countdown"),
            isBuiltIn = true,
        ),
    )
}
