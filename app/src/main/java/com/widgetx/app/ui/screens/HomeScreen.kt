package com.widgetx.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.widgetx.app.navigation.WidgetXDestination
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.library.BuiltInWidgetTemplates

@Composable
fun HomeScreen(
    runtimeData: WidgetRuntimeData,
    favoriteIds: Set<String>,
    onRefreshTelemetry: () -> Unit,
    onNavigate: (WidgetXDestination) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    val featured = listOfNotNull(
        BuiltInWidgetTemplates.all.find { it.id == "tpl_neon_clock" },
        BuiltInWidgetTemplates.all.find { it.id == "tpl_cyber_battery" },
        BuiltInWidgetTemplates.all.find { it.id == "tpl_sys_hud" },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            GlassCard(borderColor = colors.accentPrimary.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonBadge("Studio v1.0")
                    IconButton(onClick = onRefreshTelemetry) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh telemetry",
                            tint = colors.accentPrimary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "WIDGET X",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = "AI-Powered Android Widget Studio · Modular 12-module architecture with real system telemetry and validated JSON rendering.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CyberPrimaryButton(
                        label = "Explore",
                        onClick = { onNavigate(WidgetXDestination.EXPLORE) },
                        modifier = Modifier.weight(1f),
                    )
                    CyberPrimaryButton(
                        label = "AI Studio",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { onNavigate(WidgetXDestination.AI_DESIGNER) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            CyberSectionHeader(
                title = "Live System Telemetry",
                subtitle = runtimeData.deviceModel,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TelemetryTile(
                    label = "BATTERY",
                    value = runtimeData.batteryPercent?.let { "$it%" } ?: "--",
                    sub = runtimeData.batteryStatusLabel,
                    modifier = Modifier.weight(1f),
                )
                TelemetryTile(
                    label = "RAM",
                    value = runtimeData.ramUsedPercent?.let { "$it%" } ?: "--",
                    sub = runtimeData.ramSummary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryTile(
                    label = "NET",
                    value = runtimeData.networkType,
                    sub = if (runtimeData.networkConnected) "Online" else "Offline",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            CyberSectionHeader(
                title = "Featured Live Previews",
                subtitle = "Rendered from validated WidgetSpec templates",
                trailing = {
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accentPrimary,
                        modifier = Modifier.clickable { onNavigate(WidgetXDestination.EXPLORE) },
                    )
                },
            )
        }

        items(featured, key = { it.id }) { spec ->
            val isFav = spec.id in favoriteIds
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "${spec.category.displayName} · ${spec.dimensions.preset.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(spec.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) colors.accentSecondary else colors.textSecondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                WidgetPreviewRenderer(
                    spec = spec,
                    runtimeData = runtimeData,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    val colors = WidgetXThemeTokens.colors
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.accentPrimary)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, maxLines = 1)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 1)
    }
}
