package com.widgetx.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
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
import com.widgetx.core.database.entity.SavedWidgetEntity
import com.widgetx.core.database.entity.WidgetInstanceEntity
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.library.BuiltInWidgetTemplates
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LibrarySort(val label: String) {
    UPDATED("Recent"),
    NAME("Name"),
    CATEGORY("Category"),
}

private val COLLECTION_PRESETS = listOf("Default", "Gaming", "Minimal", "Daily HUD")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyWidgetsScreen(
    favoriteIds: Set<String>,
    savedWidgets: List<SavedWidgetEntity>,
    activeInstances: List<WidgetInstanceEntity>,
    runtimeData: WidgetRuntimeData,
    onRemoveFavorite: (String) -> Unit,
    onRefreshAllWidgets: () -> Unit,
    onReconfigureInstance: (Int) -> Unit,
    onEditSavedWidget: (WidgetSpec) -> Unit,
    onDuplicateSavedWidget: (WidgetSpec) -> Unit,
    onDeleteSavedWidget: (SavedWidgetEntity) -> Unit,
    onChangeCollection: (String, String) -> Unit,
    onExportSingleSpec: (WidgetSpec) -> Unit,
    onImportSingleSpec: () -> Unit,
    onBackupLibrary: () -> Unit,
    onRestoreLibrary: () -> Unit,
    onPinSavedWidget: (WidgetSpec) -> Unit,
    onExploreClick: () -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(LibrarySort.UPDATED) }
    var selectedCollection by remember { mutableStateOf<String?>(null) }

    val favorites = remember(favoriteIds) {
        BuiltInWidgetTemplates.all.filter { it.id in favoriteIds }
    }
    val allParsed = remember(savedWidgets) {
        savedWidgets.mapNotNull { entity ->
            WidgetSpecValidator.parseAndValidate(entity.specJson).spec?.let { entity to it }
        }
    }
    val collections = remember(allParsed) {
        allParsed.map { it.first.collectionName }.distinct().sorted()
    }
    val filteredSaved = remember(allParsed, searchQuery, sortMode, selectedCollection) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val base = allParsed.filter { (entity, spec) ->
            val matchesCol = selectedCollection == null || entity.collectionName == selectedCollection
            val matchesQuery = q.isEmpty() ||
                spec.name.lowercase(Locale.ROOT).contains(q) ||
                spec.category.displayName.lowercase(Locale.ROOT).contains(q) ||
                entity.collectionName.lowercase(Locale.ROOT).contains(q)
            matchesCol && matchesQuery
        }
        when (sortMode) {
            LibrarySort.UPDATED -> base.sortedByDescending { it.first.updatedAtMillis }
            LibrarySort.NAME -> base.sortedBy { it.second.name.lowercase(Locale.ROOT) }
            LibrarySort.CATEGORY -> base.sortedBy { it.second.category.displayName }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Backup / Restore / Import toolbar
        item {
            GlassCard(contentPadding = PaddingValues(14.dp)) {
                CyberSectionHeader(
                    title = "Library Tools",
                    subtitle = "SAF JSON Import/Export & Backup (no storage permission needed)",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onImportSingleSpec,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Import")
                    }
                    OutlinedButton(
                        onClick = onBackupLibrary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Backup")
                    }
                    OutlinedButton(
                        onClick = onRestoreLibrary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("  Restore")
                    }
                }
            }
        }

        // Active Home Screen instances
        item {
            CyberSectionHeader(
                title = "Home Screen Instances",
                subtitle = "${activeInstances.size} active widget(s) tracked in Room",
                trailing = {
                    IconButton(onClick = onRefreshAllWidgets) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh all widgets",
                            tint = colors.accentPrimary,
                        )
                    }
                },
            )
        }

        if (activeInstances.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = "No Home Screen widgets installed yet.",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Pin any design or add a WIDGET X Small/Medium/Large widget from your Android Home Screen picker.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        } else {
            items(activeInstances, key = { it.appWidgetId }) { instance ->
                val specName = allParsed.find { it.first.id == instance.savedWidgetId }?.second?.name
                    ?: BuiltInWidgetTemplates.all.find { it.id == instance.savedWidgetId }?.name
                    ?: instance.savedWidgetId
                val updatedStr = if (instance.lastUpdatedMillis > 0L) {
                    SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(instance.lastUpdatedMillis))
                } else "Pending"

                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = instance.customTitle.ifBlank { specName },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "ID #${instance.appWidgetId} · ${instance.refreshIntervalMinutes}m · Updated $updatedStr",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { onReconfigureInstance(instance.appWidgetId) }) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Reconfigure instance",
                                tint = colors.accentSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    NeonBadge("Active Instance", accent = colors.statusGood)
                }
            }
        }

        // Saved Custom Designs with Search, Sort, and Collections
        item {
            CyberSectionHeader(
                title = "Saved Custom Designs",
                subtitle = "${filteredSaved.size} of ${allParsed.size} shown",
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search saved widgets or collections...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibrarySort.entries.forEach { mode ->
                    FilterChip(
                        selected = sortMode == mode,
                        onClick = { sortMode = mode },
                        label = { Text("Sort: ${mode.label}") },
                    )
                }
            }
            if (collections.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCollection == null,
                            onClick = { selectedCollection = null },
                            label = { Text("All Collections") },
                        )
                    }
                    items(collections) { col ->
                        FilterChip(
                            selected = selectedCollection == col,
                            onClick = { selectedCollection = if (selectedCollection == col) null else col },
                            label = { Text(col) },
                        )
                    }
                }
            }
        }

        if (filteredSaved.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = if (allParsed.isEmpty()) "No custom designs saved yet." else "No saved designs match your filter.",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (allParsed.isEmpty()) "Create a widget, customize a template, or import a validated JSON file." else "Clear your search or collection filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        } else {
            items(filteredSaved, key = { it.first.id }) { (entity, spec) ->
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
                        Row {
                            IconButton(onClick = { onEditSavedWidget(spec) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = colors.accentPrimary)
                            }
                            IconButton(onClick = { onDuplicateSavedWidget(spec) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = colors.accentSecondary)
                            }
                            IconButton(onClick = { onExportSingleSpec(spec) }) {
                                Icon(Icons.Rounded.Upload, contentDescription = "Export JSON", tint = colors.textPrimary)
                            }
                            IconButton(onClick = { onDeleteSavedWidget(entity) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.statusError)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(COLLECTION_PRESETS) { presetCol ->
                            FilterChip(
                                selected = entity.collectionName == presetCol,
                                onClick = { onChangeCollection(entity.id, presetCol) },
                                label = { Text(presetCol) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    WidgetPreviewRenderer(
                        spec = spec,
                        runtimeData = runtimeData,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    CyberPrimaryButton(
                        label = "Pin to Home Screen",
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        onClick = { onPinSavedWidget(spec) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Favorites
        item {
            CyberSectionHeader(
                title = "Saved Favorites",
                subtitle = "${favorites.size} favorited templates persisted via DataStore",
            )
        }

        if (favorites.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = "Your favorites list is empty.",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Heart any template in Home or Explore to bookmark it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    CyberPrimaryButton(
                        label = "Browse Templates",
                        onClick = onExploreClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            items(favorites, key = { it.id }) { spec ->
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(spec.category.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        IconButton(onClick = { onRemoveFavorite(spec.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Remove favorite",
                                tint = colors.accentPrimary,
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
}
