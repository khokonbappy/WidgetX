package com.widgetx.engine

import com.widgetx.core.model.WidgetComponent

/**
 * Metadata registry of every supported component type allowed in WIDGET X specs.
 * Acts as the single source of truth shared by the Builder, AI Validator, and Renderers.
 */
data class ComponentDescriptor(
    val typeKey: String,
    val displayName: String,
    val supportsDataBinding: Boolean,
    val glanceCompatible: Boolean,
)

object ComponentRegistry {
    val supportedComponents: List<ComponentDescriptor> = listOf(
        ComponentDescriptor("text", "Text", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("clock", "Clock / World", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("battery", "Battery Indicator", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("progress", "Progress Bar", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("icon", "Icon", supportsDataBinding = false, glanceCompatible = true),
        ComponentDescriptor("shape", "Shape / Divider", supportsDataBinding = false, glanceCompatible = true),
        ComponentDescriptor("image", "Image", supportsDataBinding = false, glanceCompatible = true),
        ComponentDescriptor("weather", "Weather Info", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("music", "Music Controls", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("calendar", "Calendar Info", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("countdown", "Countdown", supportsDataBinding = false, glanceCompatible = true),
        ComponentDescriptor("metric_tile", "HUD Metric Tile", supportsDataBinding = true, glanceCompatible = true),
        ComponentDescriptor("container", "Container", supportsDataBinding = false, glanceCompatible = true),
    )

    fun descriptorFor(component: WidgetComponent): ComponentDescriptor = when (component) {
        is WidgetComponent.Text -> supportedComponents[0]
        is WidgetComponent.Clock -> supportedComponents[1]
        is WidgetComponent.BatteryIndicator -> supportedComponents[2]
        is WidgetComponent.ProgressBar -> supportedComponents[3]
        is WidgetComponent.Icon -> supportedComponents[4]
        is WidgetComponent.Shape -> supportedComponents[5]
        is WidgetComponent.Image -> supportedComponents[6]
        is WidgetComponent.WeatherInfo -> supportedComponents[7]
        is WidgetComponent.MusicControls -> supportedComponents[8]
        is WidgetComponent.CalendarInfo -> supportedComponents[9]
        is WidgetComponent.Countdown -> supportedComponents[10]
        is WidgetComponent.MetricTile -> supportedComponents[11]
        is WidgetComponent.Container -> supportedComponents[12]
    }
}
