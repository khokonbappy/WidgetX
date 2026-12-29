package com.widgetx.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.widgetx.core.database.entity.WidgetInstanceEntity
import com.widgetx.core.database.prefs.ThemeMode
import com.widgetx.core.database.prefs.UserSettings
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.preview.WidgetPreviewRenderer
import com.widgetx.core.ui.theme.WidgetXTheme
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.host.WidgetRefreshWorker
import com.widgetx.host.WidgetXGlanceWidget
import com.widgetx.library.BuiltInWidgetTemplates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Real Android AppWidget configuration activity (supports initial placement and reconfiguration).
 * Saves independent per-instance settings in Room keyed by appWidgetId and triggers Glance render.
 */
class WidgetConfigureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Default to CANCELED so pressing Back aborts widget placement cleanly
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as WidgetXApp

        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            WidgetXTheme(
                darkTheme = darkTheme,
                accentPrimary = Color(settings.accentPreset.primaryHex),
                accentSecondary = Color(settings.accentPreset.secondaryHex),
            ) {
                ConfigureWidgetScreen(
                    app = app,
                    appWidgetId = appWidgetId,
                    defaultRefreshMinutes = settings.refreshIntervalMinutes,
                    onConfirmed = {
                        setResult(
                            RESULT_OK,
                            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                        )
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun ConfigureWidgetScreen(
    app: WidgetXApp,
    appWidgetId: Int,
    defaultRefreshMinutes: Int,
    onConfirmed: () -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    val scope = rememberCoroutineScope()
    val savedEntities by app.database.widgetDao().observeSavedWidgets()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val telemetry = remember { app.telemetryProvider.snapshot() }

    val availableSpecs = remember(savedEntities) {
        val customSpecs = savedEntities.mapNotNull {
            WidgetSpecValidator.parseAndValidate(it.specJson).spec
        }
        customSpecs + BuiltInWidgetTemplates.all
    }

    var selectedId by remember { mutableStateOf(availableSpecs.first().id) }
    var customTitle by remember { mutableStateOf("") }
    var refreshInterval by remember { mutableIntStateOf(defaultRefreshMinutes) }

    // Pre-populate if user is reconfiguring an existing widget instance
    LaunchedEffect(appWidgetId) {
        val existing = withContext(Dispatchers.IO) {
            app.database.widgetDao().getInstanceById(appWidgetId)
        }
        if (existing != null) {
            selectedId = existing.savedWidgetId
            customTitle = existing.customTitle
            refreshInterval = existing.refreshIntervalMinutes
        }
    }

    val intervals = listOf(15, 30, 60, 120)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backgroundStart, colors.backgroundEnd)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    CyberSectionHeader(
                        title = "Configure Widget",
                        subtitle = "Instance #$appWidgetId · Independent settings saved in Room",
                    )
                }

                item {
                    GlassCard {
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it.take(30) },
                            label = { Text("Optional Header Label") },
                            placeholder = { Text("e.g. RIG STATUS") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Refresh Interval",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            intervals.forEach { mins ->
                                FilterChip(
                                    selected = refreshInterval == mins,
                                    onClick = { refreshInterval = mins },
                                    label = { Text("${mins}m") },
                                )
                            }
                        }
                    }
                }

                item {
                    CyberSectionHeader(title = "Select Design")
                }

                items(availableSpecs, key = { it.id }) { spec ->
                    val isSelected = spec.id == selectedId
                    val borderColor = if (isSelected) colors.accentPrimary else colors.glassBorder
                    GlassCard(
                        borderColor = borderColor,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { selectedId = spec.id },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(spec.category.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            }
                            if (isSelected) {
                                NeonBadge("Selected", accent = colors.accentPrimary)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        WidgetPreviewRenderer(
                            spec = spec,
                            runtimeData = telemetry,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clickable { }
                    .padding(16.dp),
            ) {
                CyberPrimaryButton(
                    label = "Apply Widget",
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                app.database.widgetDao().upsertInstance(
                                    WidgetInstanceEntity(
                                        appWidgetId = appWidgetId,
                                        savedWidgetId = selectedId,
                                        customTitle = customTitle.trim(),
                                        refreshIntervalMinutes = refreshInterval,
                                        lastUpdatedMillis = System.currentTimeMillis(),
                                    )
                                )
                            }
                            WidgetRefreshWorker.schedule(app, refreshInterval)
                            WidgetXGlanceWidget.updateWidget(app, appWidgetId)
                            onConfirmed()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
