package com.widgetx.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.widgetx.ai.AiConfig
import com.widgetx.ai.AiProvider
import com.widgetx.app.BuildConfig
import com.widgetx.core.database.prefs.AccentPreset
import com.widgetx.core.database.prefs.ThemeMode
import com.widgetx.core.database.prefs.UserSettings
import com.widgetx.core.model.WidgetSizePreset
import com.widgetx.core.ui.components.CyberPrimaryButton
import com.widgetx.core.ui.components.CyberSectionHeader
import com.widgetx.core.ui.components.GlassCard
import com.widgetx.core.ui.components.NeonBadge
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.data.model.DataFeedState
import com.widgetx.data.model.MarketSnapshot
import com.widgetx.data.model.WeatherSnapshot
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.engine.ComponentRegistry
import com.widgetx.library.BuiltInWidgetTemplates
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    aiConfig: AiConfig,
    weatherState: DataFeedState<WeatherSnapshot>,
    marketState: DataFeedState<MarketSnapshot>,
    autoLocationEnabled: Boolean,
    runtimeData: WidgetRuntimeData,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onDefaultSizeChange: (WidgetSizePreset) -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    onSaveAiConfig: (AiProvider, String, String, String?) -> Unit,
    onClearAiKey: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    onToggleAutoLocation: (Boolean) -> Unit,
    onSyncWeatherCity: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshMarkets: () -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    val intervals = listOf(15, 30, 60, 120)

    var selectedProvider by remember(aiConfig.provider) { mutableStateOf(aiConfig.provider) }
    var endpointInput by remember(aiConfig.endpoint) { mutableStateOf(aiConfig.endpoint) }
    var modelInput by remember(aiConfig.model) { mutableStateOf(aiConfig.model) }
    var apiKeyInput by remember { mutableStateOf("") }
    var cityInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CyberSectionHeader(
                title = "Settings",
                subtitle = "Preferences in DataStore · Secrets in AndroidKeyStore",
            )
        }

        item {
            GlassCard {
                Text("Theme Mode", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Accent Palette", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.accentPreset == preset,
                            onClick = { onAccentChange(preset) },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }
        }

        // Live external data feeds (Open-Meteo primary + wttr.in fallback + Precise GPS)
        item {
            GlassCard {
                CyberSectionHeader(
                    title = "Live Weather & Markets",
                    subtitle = "Free Open-Meteo (wttr.in fallback) · Precise GPS + manual city",
                )
                Spacer(Modifier.height(8.dp))
                FeedStatusBadge(weatherState, label = "Weather")
                Spacer(Modifier.height(6.dp))
                when (weatherState) {
                    is DataFeedState.Fresh -> {
                        val w = weatherState.data
                        Text(
                            "${w.locationLabel} (${String.format(Locale.US, "%.3f, %.3f", w.latitude, w.longitude)}) · ${w.sourceLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentPrimary,
                        )
                        Text(
                            String.format(Locale.US, "%.1f°C", w.temperatureC) +
                                (w.feelsLikeC?.let { String.format(Locale.US, " (Feels %.1f°C)", it) } ?: "") +
                                " · ${w.conditionLabel}" +
                                (w.humidityPercent?.let { " · Humidity $it%" } ?: "") +
                                (w.windSpeedKmh?.let { String.format(Locale.US, " · Wind %.1f km/h", it) } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        com.widgetx.data.system.TelemetryFormatter.formatHourlySummary(w.hourlyPoints)?.let {
                            Text("Hourly: $it", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        com.widgetx.data.system.TelemetryFormatter.formatForecastSummary(w.forecastDays, maxDays = 7)?.let {
                            Text("7-Day: $it", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }

                    is DataFeedState.Stale -> Text(
                        "${weatherState.data.locationLabel}: ${String.format(Locale.US, "%.1f°C", weatherState.data.temperatureC)} [${weatherState.data.sourceLabel}] (Stale: ${weatherState.reason})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.statusWarn,
                    )

                    is DataFeedState.Error -> Text(weatherState.message, style = MaterialTheme.typography.bodyMedium, color = colors.statusError)
                    DataFeedState.Loading -> Text("Syncing weather & GPS coordinates…", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    DataFeedState.NotConfigured -> Text("Use precise GPS or enter any city below (no API key needed).", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                CyberPrimaryButton(
                    label = "Use Precise GPS Location",
                    icon = Icons.Rounded.CloudSync,
                    onClick = onUseDeviceLocation,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        "Auto-refresh when moved ≥ 1 km",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    androidx.compose.material3.Switch(
                        checked = autoLocationEnabled,
                        onCheckedChange = onToggleAutoLocation,
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("Manual City Fallback") },
                    placeholder = { Text("e.g. Dhaka, Tokyo, London") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { if (cityInput.isNotBlank()) onSyncWeatherCity(cityInput) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Sync City")
                    }
                    OutlinedButton(
                        onClick = onRefreshWeather,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather")
                    }
                }
                Spacer(Modifier.height(12.dp))
                FeedStatusBadge(marketState, label = "Markets")
                Spacer(Modifier.height(4.dp))
                when (marketState) {
                    is DataFeedState.Fresh -> {
                        val fxLine = marketState.data.fxRates.entries.joinToString(" · ") { (k, v) -> "$k ${String.format(Locale.US, "%.2f", v)}" }
                        val cryptoLine = marketState.data.cryptoUsd.entries.joinToString(" · ") { (k, v) -> "${k.uppercase()} $${String.format(Locale.US, "%.0f", v)}" }
                        if (fxLine.isNotEmpty()) Text("FX (${marketState.data.fxBase}): $fxLine", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        if (cryptoLine.isNotEmpty()) Text("Crypto: $cryptoLine", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    }

                    is DataFeedState.Stale -> Text("Showing cached rates (Stale: ${marketState.reason})", style = MaterialTheme.typography.bodyMedium, color = colors.statusWarn)
                    is DataFeedState.Error -> Text(marketState.message, style = MaterialTheme.typography.bodyMedium, color = colors.statusError)
                    DataFeedState.Loading -> Text("Syncing FX & Crypto…", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    DataFeedState.NotConfigured -> Text("Tap below to fetch live FX and Crypto rates.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRefreshMarkets,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sync Live FX & Crypto")
                }
            }
        }

        item {
            GlassCard {
                CyberSectionHeader(
                    title = "AI Configuration",
                    subtitle = "Encrypted AES-256-GCM storage",
                )
                Spacer(Modifier.height(8.dp))
                NeonBadge(
                    label = if (aiConfig.hasApiKey) "Configured ${aiConfig.maskedKeyHint}" else "Not Configured",
                    accent = if (aiConfig.hasApiKey) colors.statusGood else colors.statusWarn,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = {
                                selectedProvider = provider
                                endpointInput = provider.defaultEndpoint
                                modelInput = provider.defaultModel
                            },
                            label = { Text(provider.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = modelInput,
                    onValueChange = { modelInput = it },
                    label = { Text("Model") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = endpointInput,
                    onValueChange = { endpointInput = it },
                    label = { Text("API Endpoint") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(if (aiConfig.hasApiKey) "Replace API Key (optional)" else "API Key") },
                    placeholder = { Text("Stored encrypted in AndroidKeyStore") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CyberPrimaryButton(
                        label = "Save AI Config",
                        icon = Icons.Rounded.Key,
                        onClick = {
                            onSaveAiConfig(
                                selectedProvider,
                                endpointInput,
                                modelInput,
                                apiKeyInput.takeIf { it.isNotBlank() },
                            )
                            apiKeyInput = ""
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (aiConfig.hasApiKey) {
                        OutlinedButton(
                            onClick = onClearAiKey,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Clear key")
                        }
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Default Widget Size", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WidgetSizePreset.entries.forEach { size ->
                        FilterChip(
                            selected = settings.defaultWidgetSize == size,
                            onClick = { onDefaultSizeChange(size) },
                            label = { Text(size.label) },
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                Text("Background Refresh Policy", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = "Respects Android WorkManager minimum interval (15 min).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    intervals.forEach { mins ->
                        FilterChip(
                            selected = settings.refreshIntervalMinutes == mins,
                            onClick = { onRefreshIntervalChange(mins) },
                            label = { Text("${mins}m") },
                        )
                    }
                }
            }
        }

        item {
            GlassCard {
                CyberSectionHeader(title = "Diagnostics")
                Spacer(Modifier.height(8.dp))
                DiagRow("App Version", BuildConfig.VERSION_NAME)
                DiagRow("Device", runtimeData.deviceModel)
                DiagRow("OS", runtimeData.androidVersion)
                DiagRow("RAM", runtimeData.ramSummary)
                DiagRow("Storage", runtimeData.storageSummary)
                DiagRow("Network", "${runtimeData.networkType} (${if (runtimeData.networkConnected) "Connected" else "Offline"})")
                DiagRow("Built-In Templates", "${BuiltInWidgetTemplates.all.size}")
                DiagRow("Registered Components", "${ComponentRegistry.supportedComponents.size}")
                DiagRow("AI Key Status", if (aiConfig.hasApiKey) "Encrypted (${aiConfig.maskedKeyHint})" else "Not set")
            }
        }
    }
}

@Composable
private fun FeedStatusBadge(state: DataFeedState<*>, label: String) {
    val colors = WidgetXThemeTokens.colors
    val (statusText, accent) = when (state) {
        is DataFeedState.Fresh -> "$label · Fresh" to colors.statusGood
        is DataFeedState.Stale -> "$label · Stale" to colors.statusWarn
        is DataFeedState.Error -> "$label · Error" to colors.statusError
        DataFeedState.Loading -> "$label · Loading" to colors.accentPrimary
        DataFeedState.NotConfigured -> "$label · Not Configured" to colors.textSecondary
    }
    NeonBadge(label = statusText, accent = accent)
}

@Composable
private fun DiagRow(label: String, value: String) {
    val colors = WidgetXThemeTokens.colors
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}
