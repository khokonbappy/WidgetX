package com.widgetx.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.widgetx.core.model.WidgetCategory
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.library.BuiltInWidgetTemplates

@Composable
fun ExploreScreen(
    runtimeData: WidgetRuntimeData,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onCustomizeTemplate: (WidgetSpec) -> Unit,
    onPinToHome: (WidgetSpec) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<WidgetCategory?>(null) }

    val filtered = remember(query, selectedCategory) {
        BuiltInWidgetTemplates.search(query, selectedCategory)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CyberSectionHeader(
                title = "Explore Catalog",
                subtitle = "${filtered.size} validated templates across 10 categories",
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search clock, battery, gaming, weather...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                    )
                }
                items(WidgetCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.displayName) },
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { spec ->
            val isFav = spec.id in favoriteIds
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NeonBadge(spec.category.displayName, accent = colors.accentSecondary)
                            Text(
                                spec.dimensions.preset.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(spec.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (isFav) colors.accentPrimary else colors.textSecondary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(spec.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                Spacer(Modifier.height(10.dp))
                WidgetPreviewRenderer(
                    spec = spec,
                    runtimeData = runtimeData,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onCustomizeTemplate(spec) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Text("  Customize")
                    }
                    CyberPrimaryButton(
                        label = "Pin",
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        onClick = { onPinToHome(spec) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = "No templates matched \"$query\".",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }
}
