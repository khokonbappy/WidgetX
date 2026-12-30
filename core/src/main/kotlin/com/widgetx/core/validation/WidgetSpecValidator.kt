package com.widgetx.core.validation

import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetSpec
import kotlinx.serialization.json.Json

data class ValidationIssue(
    val path: String,
    val message: String,
)

data class ValidationResult(
    val spec: WidgetSpec?,
    val errors: List<ValidationIssue>,
    val warnings: List<ValidationIssue> = emptyList(),
) {
    val isValid: Boolean get() = errors.isEmpty() && spec != null
}

/**
 * Validates WidgetSpec definitions (including AI-generated JSON) against strict schema,
 * bounds, depth, color format, and safe interaction rules. Never executes arbitrary code.
 */
object WidgetSpecValidator {
    private val HEX_COLOR_REGEX = Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")
    private val ID_REGEX = Regex("^[a-zA-Z0-9._-]{1,64}$")
    private val ALLOWED_ICONS = setOf(
        "bolt", "battery", "clock", "wifi", "cpu", "memory", "storage",
        "music", "weather", "calendar", "shield", "gaming", "spark", "globe", "heart",
    )
    private val ALLOWED_ROUTES = setOf(
        "home", "explore", "create", "ai_designer", "my_widgets", "settings",
    )
    private val ALLOWED_SETTINGS_TARGETS = setOf(
        "wifi", "battery", "display", "date", "device_info",
    )

    const val MAX_TOTAL_COMPONENTS = 48
    const val MAX_NESTING_DEPTH = 4

    private val strictJson = Json {
        ignoreUnknownKeys = false
        isLenient = false
        classDiscriminator = "type"
    }

    fun parseAndValidate(rawJson: String): ValidationResult {
        if (rawJson.length > 64_000) {
            return ValidationResult(
                spec = null,
                errors = listOf(ValidationIssue("root", "JSON payload exceeds 64 KB limit.")),
            )
        }
        val parsed = try {
            strictJson.decodeFromString(WidgetSpec.serializer(), rawJson)
        } catch (e: Exception) {
            return ValidationResult(
                spec = null,
                errors = listOf(ValidationIssue("root", "Invalid JSON specification: ${e.message}")),
            )
        }
        return validate(parsed)
    }

    fun validate(spec: WidgetSpec): ValidationResult {
        val errors = mutableListOf<ValidationIssue>()
        val warnings = mutableListOf<ValidationIssue>()

        if (spec.schemaVersion !in 1..WidgetSpec.CURRENT_SCHEMA_VERSION) {
            errors += ValidationIssue("schemaVersion", "Unsupported schemaVersion ${spec.schemaVersion}.")
        }
        if (!ID_REGEX.matches(spec.id)) {
            errors += ValidationIssue("id", "Widget id must match ${ID_REGEX.pattern}.")
        }
        if (spec.name.isBlank() || spec.name.length > 60) {
            errors += ValidationIssue("name", "Widget name must be between 1 and 60 characters.")
        }
        if (spec.description.length > 240) {
            errors += ValidationIssue("description", "Description must be 240 characters or fewer.")
        }

        // Dimensions
        if (spec.dimensions.columns !in 1..5) {
            errors += ValidationIssue("dimensions.columns", "Columns must be between 1 and 5.")
        }
        if (spec.dimensions.rows !in 1..5) {
            errors += ValidationIssue("dimensions.rows", "Rows must be between 1 and 5.")
        }
        if (spec.dimensions.cornerRadiusDp !in 0..48) {
            errors += ValidationIssue("dimensions.cornerRadiusDp", "Corner radius must be between 0 and 48 dp.")
        }

        // Colors & background
        checkColor(spec.background.primaryColorHex, "background.primaryColorHex", errors)
        checkColor(spec.background.secondaryColorHex, "background.secondaryColorHex", errors)
        spec.background.glowColorHex?.let { checkColor(it, "background.glowColorHex", errors) }
        if (spec.background.opacity !in 0f..1f) {
            errors += ValidationIssue("background.opacity", "Opacity must be between 0.0 and 1.0.")
        }
        if (spec.background.glowIntensity !in 0f..1f) {
            errors += ValidationIssue("background.glowIntensity", "Glow intensity must be between 0.0 and 1.0.")
        }

        checkColor(spec.palette.primaryHex, "palette.primaryHex", errors)
        checkColor(spec.palette.secondaryHex, "palette.secondaryHex", errors)
        checkColor(spec.palette.accentHex, "palette.accentHex", errors)
        checkColor(spec.palette.onSurfaceHex, "palette.onSurfaceHex", errors)
        checkColor(spec.palette.onSurfaceMutedHex, "palette.onSurfaceMutedHex", errors)

        checkColor(spec.border.colorHex, "border.colorHex", errors)
        if (spec.border.widthDp !in 0f..6f) {
            errors += ValidationIssue("border.widthDp", "Border width must be between 0 and 6 dp.")
        }
        if (spec.border.opacity !in 0f..1f) {
            errors += ValidationIssue("border.opacity", "Border opacity must be between 0.0 and 1.0.")
        }

        if (spec.padding.horizontalDp !in 0..40 || spec.padding.verticalDp !in 0..40) {
            errors += ValidationIssue("padding", "Padding must be between 0 and 40 dp.")
        }

        if (spec.typography.baseSizeSp !in 8f..48f) {
            errors += ValidationIssue("typography.baseSizeSp", "Base text size must be between 8 and 48 sp.")
        }

        spec.defaultAction?.let { validateAction(it, "defaultAction", errors) }

        if (spec.components.isEmpty()) {
            warnings += ValidationIssue("components", "Widget contains no components.")
        }

        var count = 0
        val seenIds = mutableSetOf<String>()
        fun visit(component: WidgetComponent, path: String, depth: Int) {
            count++
            if (count > MAX_TOTAL_COMPONENTS) {
                errors += ValidationIssue(path, "Exceeded maximum of $MAX_TOTAL_COMPONENTS components.")
                return
            }
            if (depth > MAX_NESTING_DEPTH) {
                errors += ValidationIssue(path, "Exceeded maximum nesting depth of $MAX_NESTING_DEPTH.")
                return
            }
            if (!ID_REGEX.matches(component.id)) {
                errors += ValidationIssue("$path.id", "Component id '${component.id}' is invalid.")
            } else if (!seenIds.add(component.id)) {
                errors += ValidationIssue("$path.id", "Duplicate component id '${component.id}'.")
            }

            component.action?.let { validateAction(it, "$path.action", errors) }

            when (component) {
                is WidgetComponent.Text -> {
                    if (component.text.length > 160) {
                        errors += ValidationIssue("$path.text", "Text length exceeds 160 characters.")
                    }
                    if (component.sizeSp !in 8f..72f) {
                        errors += ValidationIssue("$path.sizeSp", "Text size must be between 8 and 72 sp.")
                    }
                    if (component.maxLines !in 1..6) {
                        errors += ValidationIssue("$path.maxLines", "maxLines must be between 1 and 6.")
                    }
                    component.colorHex?.let { checkColor(it, "$path.colorHex", errors) }
                }

                is WidgetComponent.Clock -> {
                    if (component.sizeSp !in 12f..84f) {
                        errors += ValidationIssue("$path.sizeSp", "Clock size must be between 12 and 84 sp.")
                    }
                    if (component.label.length > 32) {
                        errors += ValidationIssue("$path.label", "Clock label must be 32 characters or fewer.")
                    }
                    component.timeZoneId?.let { tz ->
                        if (tz.isNotBlank() && !com.widgetx.core.util.TimeWidgetUtils.isValidTimeZone(tz)) {
                            errors += ValidationIssue("$path.timeZoneId", "Unsupported time zone '$tz'.")
                        }
                    }
                    component.colorHex?.let { checkColor(it, "$path.colorHex", errors) }
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.BatteryIndicator -> {
                    component.colorHex?.let { checkColor(it, "$path.colorHex", errors) }
                    checkColor(component.trackColorHex, "$path.trackColorHex", errors)
                }

                is WidgetComponent.ProgressBar -> {
                    if (component.value !in 0f..1f) {
                        errors += ValidationIssue("$path.value", "Progress value must be between 0.0 and 1.0.")
                    }
                    if (component.heightDp !in 2..28) {
                        errors += ValidationIssue("$path.heightDp", "Progress height must be between 2 and 28 dp.")
                    }
                    component.colorHex?.let { checkColor(it, "$path.colorHex", errors) }
                    checkColor(component.trackColorHex, "$path.trackColorHex", errors)
                }

                is WidgetComponent.Icon -> {
                    if (component.iconName.lowercase() !in ALLOWED_ICONS) {
                        errors += ValidationIssue("$path.iconName", "Unsupported icon '${component.iconName}'.")
                    }
                    if (component.sizeDp !in 12..64) {
                        errors += ValidationIssue("$path.sizeDp", "Icon size must be between 12 and 64 dp.")
                    }
                    component.tintHex?.let { checkColor(it, "$path.tintHex", errors) }
                }

                is WidgetComponent.Shape -> {
                    if (component.heightDp !in 1..120) {
                        errors += ValidationIssue("$path.heightDp", "Shape height must be between 1 and 120 dp.")
                    }
                    component.widthDp?.let {
                        if (it !in 1..320) errors += ValidationIssue("$path.widthDp", "Shape width must be between 1 and 320 dp.")
                    }
                    if (component.opacity !in 0f..1f) {
                        errors += ValidationIssue("$path.opacity", "Shape opacity must be between 0.0 and 1.0.")
                    }
                    component.colorHex?.let { checkColor(it, "$path.colorHex", errors) }
                }

                is WidgetComponent.Image -> {
                    if (component.uri.isNotBlank() &&
                        !component.uri.startsWith("content://") &&
                        !component.uri.startsWith("widgetx://")
                    ) {
                        errors += ValidationIssue(
                            "$path.uri",
                            "Only local content:// or widgetx:// image URIs are permitted."
                        )
                    }
                }

                is WidgetComponent.WeatherInfo -> {
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.MusicControls -> {
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.CalendarInfo -> {
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.Countdown -> {
                    if (component.label.length > 40) {
                        errors += ValidationIssue("$path.label", "Countdown label must be 40 characters or fewer.")
                    }
                    if (!com.widgetx.core.util.TimeWidgetUtils.isValidIsoDate(component.targetIsoDate)) {
                        errors += ValidationIssue("$path.targetIsoDate", "Expected ISO date YYYY-MM-DD.")
                    }
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.MetricTile -> {
                    if (component.label.length > 32) {
                        errors += ValidationIssue("$path.label", "Metric label must be 32 characters or fewer.")
                    }
                    if (component.fallbackValue.length > 48) {
                        errors += ValidationIssue("$path.fallbackValue", "Metric fallback must be 48 characters or fewer.")
                    }
                    component.accentHex?.let { checkColor(it, "$path.accentHex", errors) }
                }

                is WidgetComponent.Container -> {
                    if (component.spacingDp !in 0..32) {
                        errors += ValidationIssue("$path.spacingDp", "Container spacing must be between 0 and 32 dp.")
                    }
                    component.children.forEachIndexed { idx, child ->
                        visit(child, "$path.children[$idx]", depth + 1)
                    }
                }
            }
        }

        spec.components.forEachIndexed { index, component ->
            visit(component, "components[$index]", 1)
        }

        return ValidationResult(
            spec = if (errors.isEmpty()) spec else null,
            errors = errors,
            warnings = warnings,
        )
    }

    private fun checkColor(hex: String, path: String, errors: MutableList<ValidationIssue>) {
        if (!HEX_COLOR_REGEX.matches(hex)) {
            errors += ValidationIssue(path, "Invalid hex color '$hex'. Expected #RRGGBB or #AARRGGBB.")
        }
    }

    private fun validateAction(action: WidgetAction, path: String, errors: MutableList<ValidationIssue>) {
        when (action.type) {
            WidgetActionType.OPEN_ROUTE -> {
                if (action.target !in ALLOWED_ROUTES) {
                    errors += ValidationIssue("$path.target", "Unsupported route '${action.target}'.")
                }
            }

            WidgetActionType.OPEN_SYSTEM_SETTINGS -> {
                if (action.target !in ALLOWED_SETTINGS_TARGETS) {
                    errors += ValidationIssue("$path.target", "Unsupported settings target '${action.target}'.")
                }
            }

            WidgetActionType.OPEN_APP,
            WidgetActionType.REFRESH_WIDGET,
            WidgetActionType.MEDIA_PLAY_PAUSE,
            WidgetActionType.MEDIA_NEXT,
            WidgetActionType.MEDIA_PREV -> Unit
        }
    }

    fun encodeToJson(spec: WidgetSpec): String =
        Json {
            prettyPrint = true
            classDiscriminator = "type"
        }.encodeToString(WidgetSpec.serializer(), spec)
}
