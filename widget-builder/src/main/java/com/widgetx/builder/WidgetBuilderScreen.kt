package com.widgetx.builder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.widgetx.core.model.BackgroundType
import com.widgetx.core.model.WidgetAction
import com.widgetx.core.model.WidgetActionType
import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetComponent
import com.widgetx.core.model.WidgetDataBinding
import com.widgetx.core.model.WidgetFontFamily
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.engine.ComponentRegistry
import kotlin.math.roundToInt

private enum class BuilderTab(val label: String) {
    COMPONENTS("Components"),
    STYLE("Style"),
    LAYOUT("Layout"),
}

private val BG_SWATCH_PAIRS = listOf(
    Triple("Void Cyber", "#060B18", "#12102C"),
    Triple("Deep Violet", "#0C071A", "#210F3D"),
    Triple("Abyss Teal", "#051418", "#0A2630"),
    Triple("Obsidian", "#09090B", "#18181B"),
    Triple("Crimson Deck", "#18060E", "#2C0E1E"),
    Triple("Frost Light", "#F1F5F9", "#E2E8F0"),
)

private val ACCENT_SWATCH_PAIRS = listOf(
    Triple("Cyan", "#00E5FF", "#8B5CF6"),
    Triple("Violet", "#A855F7", "#2979FF"),
    Triple("Blue", "#38BDF8", "#6366F1"),
    Triple("Emerald", "#10B981", "#06B6D4"),
    Triple("Pink", "#EC4899", "#8B5CF6"),
    Triple("Amber", "#F59E0B", "#F43F5E"),
)

private val TEXT_SWATCHES = listOf("#F4F7FF", "#00E5FF", "#C084FC", "#9AA4BF", "#0B1224")
private val ICON_CHOICES = listOf("bolt", "battery", "clock", "wifi", "cpu", "storage", "music", "weather", "gaming", "spark")
private val ROUTE_CHOICES = listOf("home", "explore", "create", "ai_designer", "my_widgets", "settings")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetBuilderScreen(
    initialPreset: WidgetSizePreset,
    specToLoad: WidgetSpec?,
    onSpecLoadConsumed: () -> Unit,
    runtimeData: WidgetRuntimeData,
    onSaveSpec: (WidgetSpec) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    val controller = remember {
        WidgetBuilderController(WidgetBuilderController.createBlankSpec(initialPreset))
    }
    var spec by remember { mutableStateOf(controller.currentSpec) }
    var canUndo by remember { mutableStateOf(controller.canUndo) }
    var canRedo by remember { mutableStateOf(controller.canRedo) }
    var activeTab by remember { mutableStateOf(BuilderTab.COMPONENTS) }
    var expandedComponentId by remember { mutableStateOf<String?>(null) }

    fun syncState(next: WidgetSpec) {
        spec = next
        canUndo = controller.canUndo
        canRedo = controller.canRedo
    }

    LaunchedEffect(specToLoad) {
        if (specToLoad != null) {
            syncState(controller.loadSpec(specToLoad, asCopy = specToLoad.isBuiltIn))
            expandedComponentId = null
            onSpecLoadConsumed()
        }
    }

    val validation = remember(spec) { controller.validateCurrent() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CyberSectionHeader(
                title = "Visual Builder",
                subtitle = "${spec.name} · ${spec.dimensions.preset.label}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = canUndo,
                            onClick = { syncState(controller.undo()) },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) colors.accentPrimary else colors.textSecondary.copy(alpha = 0.35f),
                            )
                        }
                        IconButton(
                            enabled = canRedo,
                            onClick = { syncState(controller.redo()) },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) colors.accentPrimary else colors.textSecondary.copy(alpha = 0.35f),
                            )
                        }
                        IconButton(onClick = { syncState(controller.duplicateAsNew()) }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicate",
                                tint = colors.accentSecondary,
                            )
                        }
                    }
                },
            )
        }

        // Live preview card
        item {
            GlassCard(borderColor = if (validation.isValid) colors.accentPrimary.copy(alpha = 0.55f) else colors.statusError) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonBadge(
                        label = if (validation.isValid) "Valid Spec" else "${validation.errors.size} Error(s)",
                        accent = if (validation.isValid) colors.statusGood else colors.statusError,
                    )
                    Text(
                        text = "${spec.components.size} component(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                WidgetPreviewRenderer(
                    spec = spec,
                    runtimeData = runtimeData,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!validation.isValid) {
                    Spacer(Modifier.height(8.dp))
                    validation.errors.take(2).forEach { err ->
                        Text(
                            text = "• ${err.path}: ${err.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.statusError,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                CyberPrimaryButton(
                    label = "Save to Library",
                    icon = Icons.Rounded.Save,
                    onClick = { if (validation.isValid) onSaveSpec(spec) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Editor tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BuilderTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        when (activeTab) {
            BuilderTab.COMPONENTS -> {
                item {
                    GlassCard {
                        Text("Add Component", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComponentRegistry.supportedComponents
                                .filter { it.typeKey != "container" }
                                .forEach { desc ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            val updated = controller.addComponent(desc.typeKey)
                                            syncState(updated)
                                            expandedComponentId = updated.components.lastOrNull()?.id
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(desc.displayName) },
                                    )
                                }
                        }
                    }
                }

                itemsIndexed(spec.components, key = { _, comp -> comp.id }) { index, comp ->
                    val expanded = expandedComponentId == comp.id
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { expandedComponentId = if (expanded) null else comp.id },
                            ) {
                                Text(
                                    text = ComponentRegistry.descriptorFor(comp).displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "ID: ${comp.id}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Row {
                                IconButton(
                                    enabled = index > 0,
                                    onClick = { syncState(controller.moveComponentUp(comp.id)) },
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = index < spec.components.lastIndex,
                                    onClick = { syncState(controller.moveComponentDown(comp.id)) },
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { expandedComponentId = if (expanded) null else comp.id }) {
                                    Icon(
                                        Icons.Rounded.Tune,
                                        contentDescription = "Edit component",
                                        tint = if (expanded) colors.accentPrimary else colors.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { syncState(controller.removeComponent(comp.id)) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete component",
                                        tint = colors.statusError,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        if (expanded) {
                            Spacer(Modifier.height(10.dp))
                            ComponentPropertyEditor(
                                component = comp,
                                onUpdate = { updated ->
                                    syncState(controller.updateComponent(comp.id) { updated })
                                },
                            )
                        }
                    }
                }
            }

            BuilderTab.STYLE -> {
                item {
                    GlassCard {
                        Text("Background Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BackgroundType.entries.forEach { bgType ->
                                FilterChip(
                                    selected = spec.background.type == bgType,
                                    onClick = { syncState(controller.updateBackgroundType(bgType)) },
                                    label = { Text(bgType.name.replace('_', ' ')) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Background Palette", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BG_SWATCH_PAIRS.forEach { (label, primary, secondary) ->
                                ColorPairSwatch(
                                    label = label,
                                    primaryHex = primary,
                                    selected = spec.background.primaryColorHex.equals(primary, ignoreCase = true),
                                    onClick = { syncState(controller.updateBackgroundColors(primary, secondary)) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Background Opacity (${(spec.background.opacity * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Slider(
                            value = spec.background.opacity,
                            onValueChange = { syncState(controller.updateBackgroundOpacity(it)) },
                            valueRange = 0.2f..1f,
                        )
                    }
                }

                item {
                    GlassCard {
                        Text("Accent & Text Colors", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ACCENT_SWATCH_PAIRS.forEach { (label, primary, secondary) ->
                                ColorPairSwatch(
                                    label = label,
                                    primaryHex = primary,
                                    selected = spec.palette.primaryHex.equals(primary, ignoreCase = true),
                                    onClick = {
                                        syncState(controller.updateAccentPalette(primary, secondary))
                                        syncState(controller.updateBorder(colorHex = primary))
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Primary Text Color", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TEXT_SWATCHES.forEach { hex ->
                                val c = parseColorSafe(hex)
                                val selected = spec.palette.onSurfaceHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) colors.accentPrimary else colors.glassBorder,
                                            shape = CircleShape,
                                        )
                                        .clickable { syncState(controller.updateTextColor(hex)) },
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Border Outline", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Switch(
                                checked = spec.border.enabled,
                                onCheckedChange = { syncState(controller.updateBorder(enabled = it)) },
                            )
                        }
                        if (spec.border.enabled) {
                            Text(
                                text = "Border Width (${"%.1f".format(spec.border.widthDp)} dp)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Slider(
                                value = spec.border.widthDp,
                                onValueChange = { syncState(controller.updateBorder(widthDp = it)) },
                                valueRange = 0.5f..4f,
                            )
                        }
                        Text(
                            text = "Corner Radius (${spec.dimensions.cornerRadiusDp} dp)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Slider(
                            value = spec.dimensions.cornerRadiusDp.toFloat(),
                            onValueChange = { syncState(controller.updateCornerRadius(it.roundToInt())) },
                            valueRange = 0f..36f,
                        )
                        Text(
                            text = "Padding (${spec.padding.horizontalDp}h / ${spec.padding.verticalDp}v dp)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Slider(
                            value = spec.padding.horizontalDp.toFloat(),
                            onValueChange = {
                                val v = it.roundToInt()
                                syncState(controller.updatePadding(v, (v * 0.85f).roundToInt()))
                            },
                            valueRange = 4f..28f,
                        )
                    }
                }
            }

            BuilderTab.LAYOUT -> {
                item {
                    GlassCard {
                        OutlinedTextField(
                            value = spec.name,
                            onValueChange = { syncState(controller.updateName(it)) },
                            label = { Text("Widget Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Dimensions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WidgetSizePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = spec.dimensions.preset == preset,
                                    onClick = { syncState(controller.updateDimensionPreset(preset)) },
                                    label = { Text(preset.label) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Category", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WidgetCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = spec.category == cat,
                                    onClick = { syncState(controller.updateCategory(cat)) },
                                    label = { Text(cat.displayName) },
                                )
                            }
                        }
                    }
                }

                item {
                    GlassCard {
                        Text("Body Font", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WidgetFontFamily.entries.forEach { font ->
                                FilterChip(
                                    selected = spec.typography.bodyFont == font,
                                    onClick = { syncState(controller.updateTypography(bodyFont = font)) },
                                    label = { Text(font.name.replace('_', ' ')) },
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Tap Action Route", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ROUTE_CHOICES.forEach { route ->
                                FilterChip(
                                    selected = spec.defaultAction?.type == WidgetActionType.OPEN_ROUTE &&
                                        spec.defaultAction?.target == route,
                                    onClick = {
                                        syncState(controller.updateDefaultAction(WidgetAction(WidgetActionType.OPEN_ROUTE, route)))
                                    },
                                    label = { Text(route.replace('_', ' ')) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComponentPropertyEditor(
    component: WidgetComponent,
    onUpdate: (WidgetComponent) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (component) {
            is WidgetComponent.Text -> {
                OutlinedTextField(
                    value = component.text,
                    onValueChange = { onUpdate(component.copy(text = it.take(160))) },
                    label = { Text("Text Content") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Size (${component.sizeSp.roundToInt()} sp)", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Slider(
                    value = component.sizeSp,
                    onValueChange = { onUpdate(component.copy(sizeSp = it)) },
                    valueRange = 10f..36f,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Bold", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.bold, onCheckedChange = { onUpdate(component.copy(bold = it)) })
                }
                Text("Live Binding", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        WidgetDataBinding.NONE,
                        WidgetDataBinding.DEVICE_MODEL,
                        WidgetDataBinding.NETWORK_TYPE,
                        WidgetDataBinding.NETWORK_DOWN_SPEED,
                        WidgetDataBinding.BATTERY_PERCENT,
                        WidgetDataBinding.BATTERY_TEMP,
                        WidgetDataBinding.BATTERY_HEALTH,
                        WidgetDataBinding.CPU_INFO,
                        WidgetDataBinding.SYSTEM_UPTIME,
                        WidgetDataBinding.WEATHER_TEMP,
                        WidgetDataBinding.WEATHER_HUMIDITY,
                        WidgetDataBinding.WEATHER_FORECAST,
                    ).forEach { bind ->
                        FilterChip(
                            selected = component.binding == bind,
                            onClick = { onUpdate(component.copy(binding = bind)) },
                            label = { Text(bind.name.replace('_', ' ')) },
                        )
                    }
                }
            }

            is WidgetComponent.Clock -> {
                OutlinedTextField(
                    value = component.label,
                    onValueChange = { onUpdate(component.copy(label = it.take(32))) },
                    label = { Text("Clock Label (optional)") },
                    placeholder = { Text("e.g. DHAKA, TOKYO, LOCAL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Time Zone", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(null to "Local", "UTC" to "UTC", "Asia/Dhaka" to "Dhaka", "Asia/Tokyo" to "Tokyo", "Europe/London" to "London", "America/New_York" to "NYC").forEach { (tzId, label) ->
                        FilterChip(
                            selected = component.timeZoneId == tzId,
                            onClick = { onUpdate(component.copy(timeZoneId = tzId)) },
                            label = { Text(label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("24-Hour Format", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.use24Hour, onCheckedChange = { onUpdate(component.copy(use24Hour = it)) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show Date", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.showDate, onCheckedChange = { onUpdate(component.copy(showDate = it)) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show Seconds", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.showSeconds, onCheckedChange = { onUpdate(component.copy(showSeconds = it)) })
                }
                Text("Size (${component.sizeSp.roundToInt()} sp)", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Slider(
                    value = component.sizeSp,
                    onValueChange = { onUpdate(component.copy(sizeSp = it)) },
                    valueRange = 18f..56f,
                )
            }

            is WidgetComponent.Countdown -> {
                OutlinedTextField(
                    value = component.label,
                    onValueChange = { onUpdate(component.copy(label = it.take(40))) },
                    label = { Text("Countdown Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = component.targetIsoDate,
                    onValueChange = { onUpdate(component.copy(targetIsoDate = it.take(10))) },
                    label = { Text("Target Date (YYYY-MM-DD)") },
                    placeholder = { Text("2027-01-01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            is WidgetComponent.MetricTile -> {
                OutlinedTextField(
                    value = component.label,
                    onValueChange = { onUpdate(component.copy(label = it.take(32))) },
                    label = { Text("Tile Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Metric Binding", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        WidgetDataBinding.BATTERY_TEMP,
                        WidgetDataBinding.BATTERY_HEALTH,
                        WidgetDataBinding.BATTERY_VOLTAGE,
                        WidgetDataBinding.BATTERY_PLUG_TYPE,
                        WidgetDataBinding.CPU_INFO,
                        WidgetDataBinding.CPU_USAGE_PERCENT,
                        WidgetDataBinding.SYSTEM_UPTIME,
                        WidgetDataBinding.NETWORK_DOWN_SPEED,
                        WidgetDataBinding.NETWORK_UP_SPEED,
                        WidgetDataBinding.WEATHER_TEMP,
                        WidgetDataBinding.WEATHER_HUMIDITY,
                        WidgetDataBinding.WEATHER_WIND,
                    ).forEach { bind ->
                        FilterChip(
                            selected = component.binding == bind,
                            onClick = { onUpdate(component.copy(binding = bind)) },
                            label = { Text(bind.name.replace('_', ' ')) },
                        )
                    }
                }
            }

            is WidgetComponent.ProgressBar -> {
                OutlinedTextField(
                    value = component.label,
                    onValueChange = { onUpdate(component.copy(label = it.take(24))) },
                    label = { Text("Meter Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        WidgetDataBinding.BATTERY_PERCENT,
                        WidgetDataBinding.RAM_USED_PERCENT,
                        WidgetDataBinding.STORAGE_USED_PERCENT,
                    ).forEach { bind ->
                        FilterChip(
                            selected = component.binding == bind,
                            onClick = { onUpdate(component.copy(binding = bind)) },
                            label = { Text(bind.name.substringBefore('_')) },
                        )
                    }
                }
                Text("Height (${component.heightDp} dp)", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Slider(
                    value = component.heightDp.toFloat(),
                    onValueChange = { onUpdate(component.copy(heightDp = it.roundToInt())) },
                    valueRange = 4f..18f,
                )
            }

            is WidgetComponent.BatteryIndicator -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show Percentage", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.showPercentage, onCheckedChange = { onUpdate(component.copy(showPercentage = it)) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Show Charging Status", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = component.showStatus, onCheckedChange = { onUpdate(component.copy(showStatus = it)) })
                }
            }

            is WidgetComponent.Icon -> {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ICON_CHOICES.forEach { glyph ->
                        FilterChip(
                            selected = component.iconName == glyph,
                            onClick = { onUpdate(component.copy(iconName = glyph)) },
                            label = { Text(glyph) },
                        )
                    }
                }
            }

            is WidgetComponent.Shape -> {
                Text("Thickness (${component.heightDp} dp)", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Slider(
                    value = component.heightDp.toFloat(),
                    onValueChange = { onUpdate(component.copy(heightDp = it.roundToInt())) },
                    valueRange = 1f..16f,
                )
            }

            else -> {
                Text(
                    text = "Bound to system/provider slot. Styling follows the widget accent palette.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ColorPairSwatch(
    label: String,
    primaryHex: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.accentPrimary.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) colors.accentPrimary else colors.glassBorder,
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(parseColorSafe(primaryHex))
                .border(0.5.dp, Color.White.copy(alpha = 0.3f), CircleShape),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

private fun parseColorSafe(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF00E5FF))
