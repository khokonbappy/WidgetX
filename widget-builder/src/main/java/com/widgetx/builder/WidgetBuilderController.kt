package com.widgetx.builder

import com.widgetx.core.model.BackgroundType
import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetFontFamily
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.validation.ValidationResult
import com.widgetx.core.validation.WidgetSpecValidator
import java.util.UUID

/**
 * Pure Kotlin state controller for the Visual Widget Builder (Phase 4).
 * Wraps BuilderHistoryState for undo/redo across all spec edits and ensures unique component IDs.
 */
class WidgetBuilderController(initial: WidgetSpec = createBlankSpec()) {
    private var history = BuilderHistoryState(initial)

    val currentSpec: WidgetSpec get() = history.current
    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo

    fun validateCurrent(): ValidationResult = WidgetSpecValidator.validate(currentSpec)

    fun loadSpec(spec: WidgetSpec, asCopy: Boolean = false): WidgetSpec {
        val loaded = if (asCopy) {
            spec.copy(
                id = newWidgetId(),
                name = "${spec.name.take(50)} Copy",
                isBuiltIn = false,
            )
        } else {
            spec.copy(isBuiltIn = false)
        }
        history = BuilderHistoryState(loaded)
        return loaded
    }

    fun duplicateAsNew(): WidgetSpec {
        val copy = currentSpec.copy(
            id = newWidgetId(),
            name = "${currentSpec.name.take(50)} Copy",
            isBuiltIn = false,
        )
        history.push(copy)
        return copy
    }

    fun undo(): WidgetSpec = history.undo()
    fun redo(): WidgetSpec = history.redo()

    fun updateName(name: String): WidgetSpec = commit(currentSpec.copy(name = name.take(60)))
    fun updateDescription(desc: String): WidgetSpec = commit(currentSpec.copy(description = desc.take(240)))
    fun updateCategory(category: WidgetCategory): WidgetSpec = commit(currentSpec.copy(category = category))

    fun updateDimensionPreset(preset: WidgetSizePreset): WidgetSpec =
        commit(
            currentSpec.copy(
                dimensions = currentSpec.dimensions.copy(
                    preset = preset,
                    columns = preset.columns,
                    rows = preset.rows,
                )
            )
        )

    fun updateCornerRadius(radiusDp: Int): WidgetSpec =
        commit(
            currentSpec.copy(
                dimensions = currentSpec.dimensions.copy(cornerRadiusDp = radiusDp.coerceIn(0, 48))
            )
        )

    fun updatePadding(horizontalDp: Int, verticalDp: Int): WidgetSpec =
        commit(
            currentSpec.copy(
                padding = currentSpec.padding.copy(
                    horizontalDp = horizontalDp.coerceIn(0, 40),
                    verticalDp = verticalDp.coerceIn(0, 40),
                )
            )
        )

    fun updateBackgroundType(type: BackgroundType): WidgetSpec =
        commit(currentSpec.copy(background = currentSpec.background.copy(type = type)))

    fun updateBackgroundColors(primaryHex: String, secondaryHex: String): WidgetSpec =
        commit(
            currentSpec.copy(
                background = currentSpec.background.copy(
                    primaryColorHex = primaryHex,
                    secondaryColorHex = secondaryHex,
                )
            )
        )

    fun updateBackgroundOpacity(opacity: Float): WidgetSpec =
        commit(
            currentSpec.copy(
                background = currentSpec.background.copy(opacity = opacity.coerceIn(0f, 1f))
            )
        )

    fun updateBorder(
        enabled: Boolean = currentSpec.border.enabled,
        colorHex: String = currentSpec.border.colorHex,
        widthDp: Float = currentSpec.border.widthDp,
        opacity: Float = currentSpec.border.opacity,
    ): WidgetSpec =
        commit(
            currentSpec.copy(
                border = currentSpec.border.copy(
                    enabled = enabled,
                    colorHex = colorHex,
                    widthDp = widthDp.coerceIn(0f, 6f),
                    opacity = opacity.coerceIn(0f, 1f),
                )
            )
        )

    fun updateAccentPalette(primaryHex: String, secondaryHex: String): WidgetSpec =
        commit(
            currentSpec.copy(
                palette = currentSpec.palette.copy(
                    primaryHex = primaryHex,
                    secondaryHex = secondaryHex,
                    accentHex = primaryHex,
                )
            )
        )

    fun updateTextColor(onSurfaceHex: String, onSurfaceMutedHex: String = currentSpec.palette.onSurfaceMutedHex): WidgetSpec =
        commit(
            currentSpec.copy(
                palette = currentSpec.palette.copy(
                    onSurfaceHex = onSurfaceHex,
                    onSurfaceMutedHex = onSurfaceMutedHex,
                )
            )
        )

    fun updateTypography(
        displayFont: WidgetFontFamily = currentSpec.typography.displayFont,
        bodyFont: WidgetFontFamily = currentSpec.typography.bodyFont,
        baseSizeSp: Float = currentSpec.typography.baseSizeSp,
    ): WidgetSpec =
        commit(
            currentSpec.copy(
                typography = currentSpec.typography.copy(
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    baseSizeSp = baseSizeSp.coerceIn(8f, 48f),
                )
            )
        )

    fun updateDefaultAction(action: WidgetAction?): WidgetSpec =
        commit(currentSpec.copy(defaultAction = action))

    fun addComponent(typeKey: String): WidgetSpec {
        val cid = newComponentId(typeKey)
        val accent = currentSpec.palette.primaryHex
        val component: WidgetComponent = when (typeKey) {
            "text" -> WidgetComponent.Text(
                id = cid,
                text = "CYBER STATUS",
                sizeSp = 14f,
                colorHex = currentSpec.palette.onSurfaceHex,
                fontFamily = currentSpec.typography.bodyFont,
            )
            "clock" -> WidgetComponent.Clock(
                id = cid,
                use24Hour = true,
                showDate = true,
                sizeSp = 34f,
                colorHex = currentSpec.palette.onSurfaceHex,
                accentHex = accent,
            )
            "battery" -> WidgetComponent.BatteryIndicator(
                id = cid,
                showPercentage = true,
                showStatus = true,
                colorHex = accent,
            )
            "progress" -> WidgetComponent.ProgressBar(
                id = cid,
                label = "RAM",
                colorHex = accent,
                binding = WidgetDataBinding.RAM_USED_PERCENT,
            )
            "icon" -> WidgetComponent.Icon(
                id = cid,
                iconName = "bolt",
                sizeDp = 22,
                tintHex = accent,
            )
            "shape" -> WidgetComponent.Shape(
                id = cid,
                heightDp = 2,
                cornerRadiusDp = 4,
                colorHex = accent,
                opacity = 0.75f,
            )
            "image" -> WidgetComponent.Image(
                id = cid,
                uri = "",
                contentDescription = "Custom Image",
            )
            "weather" -> WidgetComponent.WeatherInfo(id = cid, showCondition = true, showDetails = true, accentHex = accent)
            "music" -> WidgetComponent.MusicControls(id = cid, showTrackInfo = true, accentHex = accent)
            "calendar" -> WidgetComponent.CalendarInfo(id = cid, accentHex = accent)
            "countdown" -> WidgetComponent.Countdown(
                id = cid,
                label = "EVENT",
                targetIsoDate = "2027-01-01",
                accentHex = accent,
            )
            "metric_tile" -> WidgetComponent.MetricTile(
                id = cid,
                label = "TEMP",
                fallbackValue = "--",
                accentHex = accent,
                binding = WidgetDataBinding.BATTERY_TEMP,
            )
            else -> return currentSpec
        }
        return commit(currentSpec.copy(components = currentSpec.components + component))
    }

    fun removeComponent(componentId: String): WidgetSpec =
        commit(currentSpec.copy(components = currentSpec.components.filterNot { it.id == componentId }))

    fun moveComponentUp(componentId: String): WidgetSpec {
        val list = currentSpec.components.toMutableList()
        val idx = list.indexOfFirst { it.id == componentId }
        if (idx <= 0) return currentSpec
        val item = list.removeAt(idx)
        list.add(idx - 1, item)
        return commit(currentSpec.copy(components = list))
    }

    fun moveComponentDown(componentId: String): WidgetSpec {
        val list = currentSpec.components.toMutableList()
        val idx = list.indexOfFirst { it.id == componentId }
        if (idx < 0 || idx >= list.lastIndex) return currentSpec
        val item = list.removeAt(idx)
        list.add(idx + 1, item)
        return commit(currentSpec.copy(components = list))
    }

    fun updateComponent(
        componentId: String,
        transform: (WidgetComponent) -> WidgetComponent,
    ): WidgetSpec {
        val updated = currentSpec.components.map { comp ->
            if (comp.id == componentId) transform(comp) else comp
        }
        return commit(currentSpec.copy(components = updated))
    }

    private fun commit(next: WidgetSpec): WidgetSpec {
        history.push(next)
        return history.current
    }

    companion object {
        fun newWidgetId(): String = "custom_${UUID.randomUUID().toString().take(8)}"

        private fun newComponentId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().take(6)}"

        fun createBlankSpec(preset: WidgetSizePreset = WidgetSizePreset.MEDIUM): WidgetSpec =
            WidgetSpec(
                id = newWidgetId(),
                name = "Custom Cyber Widget",
                category = WidgetCategory.CLOCK_TIME,
                description = "Custom widget built in WIDGET X Studio.",
                dimensions = com.widgetx.core.model.WidgetDimensions(preset = preset),
                components = listOf(
                    WidgetComponent.Clock(
                        id = newComponentId("clock"),
                        use24Hour = true,
                        showDate = true,
                        sizeSp = 34f,
                        accentHex = "#00E5FF",
                    ),
                    WidgetComponent.ProgressBar(
                        id = newComponentId("progress"),
                        label = "BATTERY",
                        binding = WidgetDataBinding.BATTERY_PERCENT,
                        colorHex = "#A855F7",
                    ),
                ),
                defaultAction = WidgetAction(WidgetActionType.OPEN_ROUTE, "home"),
            )
    }
}
