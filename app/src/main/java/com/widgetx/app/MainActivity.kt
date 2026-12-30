package com.widgetx.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.widgetx.app.navigation.WidgetXDestination
import com.widgetx.app.ui.screens.AiDesignerScreen
import com.widgetx.app.ui.screens.CreateScreen
import com.widgetx.app.ui.screens.ExploreScreen
import com.widgetx.app.ui.screens.HomeScreen
import com.widgetx.app.ui.screens.MyWidgetsScreen
import com.widgetx.app.ui.screens.SettingsScreen
import com.widgetx.builder.WidgetBuilderController
import com.widgetx.core.backup.BackupWidgetEntry
import com.widgetx.core.backup.WidgetLibraryBackup
import com.widgetx.core.backup.WidgetXBackupBundle
import com.widgetx.core.database.entity.SavedWidgetEntity
import com.widgetx.core.database.entity.WidgetInstanceEntity
import com.widgetx.core.database.prefs.ThemeMode
import com.widgetx.core.database.prefs.UserSettings
import com.widgetx.core.model.WidgetSpec
import com.widgetx.core.ui.theme.WidgetXTheme
import com.widgetx.core.ui.theme.WidgetXThemeTokens
import com.widgetx.core.validation.WidgetSpecValidator
import com.widgetx.data.model.WidgetRuntimeData
import com.widgetx.host.PinResult
import com.widgetx.host.WidgetPinHelper
import com.widgetx.host.WidgetRefreshWorker
import com.widgetx.host.WidgetXGlanceWidget
import com.widgetx.renderer.WidgetLaunchExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = intent?.getStringExtra(WidgetLaunchExtras.EXTRA_ROUTE)
        val app = application as WidgetXApp

        setContent {
            val settings by app.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
            val savedWidgets by app.database.widgetDao().observeSavedWidgets()
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val activeInstances by app.database.widgetDao().observeInstances()
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            var runtimeData by remember { mutableStateOf(app.telemetryProvider.snapshot()) }
            LaunchedEffect(Unit) {
                while (true) {
                    runtimeData = app.telemetryProvider.snapshot()
                    delay(15_000L)
                }
            }

            WidgetXTheme(
                darkTheme = darkTheme,
                accentPrimary = Color(settings.accentPreset.primaryHex),
                accentSecondary = Color(settings.accentPreset.secondaryHex),
            ) {
                WidgetXRoot(
                    settings = settings,
                    runtimeData = runtimeData,
                    savedWidgets = savedWidgets,
                    activeInstances = activeInstances,
                    deepLinkRoute = pendingRoute,
                    onDeepLinkConsumed = { pendingRoute = null },
                    onRefreshTelemetry = { runtimeData = app.telemetryProvider.snapshot() },
                    app = app,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra(WidgetLaunchExtras.EXTRA_ROUTE)
    }
}

@Composable
private fun WidgetXRoot(
    settings: UserSettings,
    runtimeData: WidgetRuntimeData,
    savedWidgets: List<SavedWidgetEntity>,
    activeInstances: List<WidgetInstanceEntity>,
    deepLinkRoute: String?,
    onDeepLinkConsumed: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    app: WidgetXApp,
) {
    val scope = rememberCoroutineScope()
    val colors = WidgetXThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(WidgetXDestination.HOME) }
    var pendingBuilderSpec by remember { mutableStateOf<WidgetSpec?>(null) }
    var aiConfig by remember { mutableStateOf(app.aiCredentialStore.loadConfig()) }
    var weatherState by remember { mutableStateOf(app.weatherProvider.readCachedState()) }
    var marketState by remember { mutableStateOf(app.marketProvider.readCachedState()) }
    var autoLocationEnabled by remember { mutableStateOf(app.externalDataCache.isAutoLocationEnabled()) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val syncFromDeviceGps: (Boolean) -> Unit = { forceFetch ->
        scope.launch {
            if (!com.widgetx.data.system.DeviceLocationHelper.hasAnyLocationPermission(app)) {
                snackbarHostState.showSnackbar("Location permission required — or enter a city manually below.")
                return@launch
            }
            if (forceFetch) weatherState = com.widgetx.data.model.DataFeedState.Loading
            val coords = com.widgetx.data.system.DeviceLocationHelper.fetchBestCoordinates(app)
            if (coords == null) {
                if (forceFetch) {
                    weatherState = com.widgetx.data.model.DataFeedState.Error(
                        "Unable to read GPS fix. Enable Location or enter a city manually."
                    )
                }
                return@launch
            }
            val prev = app.externalDataCache.getWeatherLocation()
            val moved = prev == null || com.widgetx.data.system.DeviceLocationHelper.hasMovedSignificantly(
                prev.latitude,
                prev.longitude,
                coords.latitude,
                coords.longitude,
                thresholdMeters = 1_000f,
            )
            if (forceFetch || moved) {
                app.externalDataCache.setAutoLocationEnabled(true)
                autoLocationEnabled = true
                weatherState = app.weatherProvider.configureCoordinatesAndFetch(coords.latitude, coords.longitude)
                onRefreshTelemetry()
                WidgetXGlanceWidget.updateAll(app)
                if (forceFetch) {
                    val precision = if (coords.isPrecise) "precise GPS" else "approximate location"
                    snackbarHostState.showSnackbar("Weather synced using $precision.")
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val fine = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            syncFromDeviceGps(true)
        } else {
            app.externalDataCache.setAutoLocationEnabled(false)
            autoLocationEnabled = false
            scope.launch {
                snackbarHostState.showSnackbar("Location denied. Use Manual City Fallback to get live weather.")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoLocationEnabled && com.widgetx.data.system.DeviceLocationHelper.hasAnyLocationPermission(app)) {
            syncFromDeviceGps(false)
        }
    }

    val exportSingleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val payload = pendingExportJson
        pendingExportJson = null
        if (uri != null && payload != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(if (ok) "Exported widget JSON." else "Failed to write export file.")
            }
        }
    }

    val importSingleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                val spec = raw?.let { WidgetLibraryBackup.importSingleSpec(it) }
                if (spec != null) {
                    val fresh = spec.copy(id = WidgetBuilderController.newWidgetId(), isBuiltIn = false)
                    val encoded = WidgetSpecValidator.encodeToJson(fresh)
                    withContext(Dispatchers.IO) {
                        app.database.widgetDao().upsertWidget(
                            SavedWidgetEntity(
                                id = fresh.id,
                                name = fresh.name,
                                category = fresh.category.name,
                                specJson = encoded,
                                updatedAtMillis = System.currentTimeMillis(),
                            )
                        )
                    }
                    snackbarHostState.showSnackbar("Imported \"${fresh.name}\" into My Library.")
                } else {
                    snackbarHostState.showSnackbar("Rejected: file is not a valid WidgetSpec JSON.")
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val entries = savedWidgets.mapNotNull { entity ->
                    WidgetSpecValidator.parseAndValidate(entity.specJson).spec?.let {
                        BackupWidgetEntry(
                            spec = it,
                            collectionName = entity.collectionName,
                            isFavorite = entity.isFavorite,
                        )
                    }
                }
                val bundle = WidgetXBackupBundle(
                    favoriteTemplateIds = settings.favoriteTemplateIds.toList(),
                    widgets = entries,
                )
                val encoded = WidgetLibraryBackup.encodeBundle(bundle)
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openOutputStream(uri)?.use { it.write(encoded.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                snackbarHostState.showSnackbar(
                    if (ok) "Backup saved (${entries.size} widget(s))." else "Failed to write backup file."
                )
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (raw == null) {
                    snackbarHostState.showSnackbar("Could not read selected backup file.")
                    return@launch
                }
                val report = WidgetLibraryBackup.decodeAndValidateBundle(raw)
                if (report.errorMessage != null) {
                    snackbarHostState.showSnackbar(report.errorMessage ?: "Invalid backup.")
                    return@launch
                }
                val now = System.currentTimeMillis()
                withContext(Dispatchers.IO) {
                    report.validWidgets.forEach { entry ->
                        app.database.widgetDao().upsertWidget(
                            SavedWidgetEntity(
                                id = entry.spec.id,
                                name = entry.spec.name,
                                category = entry.spec.category.name,
                                specJson = WidgetSpecValidator.encodeToJson(entry.spec),
                                collectionName = entry.collectionName,
                                isFavorite = entry.isFavorite,
                                updatedAtMillis = now,
                            )
                        )
                    }
                }
                app.preferences.mergeFavorites(report.favoriteTemplateIds)
                snackbarHostState.showSnackbar(
                    "Restored ${report.validWidgets.size} widget(s)" +
                        if (report.rejectedCount > 0) " (${report.rejectedCount} invalid skipped)." else "."
                )
            }
        }
    }

    LaunchedEffect(deepLinkRoute) {
        if (!deepLinkRoute.isNullOrBlank()) {
            WidgetXDestination.entries.find { it.route == deepLinkRoute }?.let {
                currentTab = it
            }
            onDeepLinkConsumed()
        }
    }

    val pinTemplate: (WidgetSpec) -> Unit = { spec ->
        val result = WidgetPinHelper.requestPin(app, spec.dimensions.preset, spec.id)
        scope.launch {
            val message = when (result) {
                PinResult.REQUESTED -> "Launcher prompt opened for ${spec.name} (${spec.dimensions.preset.label})."
                PinResult.UNSUPPORTED_LAUNCHER -> "This launcher doesn't support in-app pinning. Add WIDGET X from your Home Screen widget picker."
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val saveSpecToRoom: (WidgetSpec) -> Unit = { spec ->
        val validation = WidgetSpecValidator.validate(spec)
        val valid = validation.spec
        if (valid != null) {
            scope.launch {
                val now = System.currentTimeMillis()
                val json = WidgetSpecValidator.encodeToJson(valid)
                withContext(Dispatchers.IO) {
                    app.database.widgetDao().upsertWidget(
                        SavedWidgetEntity(
                            id = valid.id,
                            name = valid.name,
                            category = valid.category.name,
                            specJson = json,
                            updatedAtMillis = now,
                        )
                    )
                }
                // Live-update any active Home Screen widget instance using this design
                activeInstances
                    .filter { it.savedWidgetId == valid.id }
                    .forEach { WidgetXGlanceWidget.updateWidget(app, it.appWidgetId) }
                snackbarHostState.showSnackbar("Saved \"${valid.name}\" to My Library.")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Cannot save: ${validation.errors.firstOrNull()?.message ?: "Invalid spec"}")
            }
        }
    }

    val refreshAllWidgets: () -> Unit = {
        scope.launch {
            val count = WidgetXGlanceWidget.updateAll(app)
            onRefreshTelemetry()
            snackbarHostState.showSnackbar(
                if (count > 0) "Refreshed $count Home Screen widget(s)." else "No active Home Screen widgets placed yet."
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backgroundStart, colors.backgroundEnd)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                CyberBottomBar(
                    current = currentTab,
                    onSelect = { currentTab = it },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                Crossfade(targetState = currentTab, label = "tab_crossfade") { destination ->
                    when (destination) {
                        WidgetXDestination.HOME -> HomeScreen(
                            runtimeData = runtimeData,
                            favoriteIds = settings.favoriteTemplateIds,
                            onRefreshTelemetry = onRefreshTelemetry,
                            onNavigate = { currentTab = it },
                            onToggleFavorite = { id -> scope.launch { app.preferences.toggleFavorite(id) } },
                        )

                        WidgetXDestination.EXPLORE -> ExploreScreen(
                            runtimeData = runtimeData,
                            favoriteIds = settings.favoriteTemplateIds,
                            onToggleFavorite = { id -> scope.launch { app.preferences.toggleFavorite(id) } },
                            onCustomizeTemplate = { spec ->
                                pendingBuilderSpec = spec
                                currentTab = WidgetXDestination.CREATE
                            },
                            onPinToHome = pinTemplate,
                        )

                        WidgetXDestination.CREATE -> CreateScreen(
                            defaultSize = settings.defaultWidgetSize,
                            specToEdit = pendingBuilderSpec,
                            onSpecLoadConsumed = { pendingBuilderSpec = null },
                            runtimeData = runtimeData,
                            onSaveSpec = saveSpecToRoom,
                        )

                        WidgetXDestination.AI_DESIGNER -> AiDesignerScreen(
                            runtimeData = runtimeData,
                            aiConfig = aiConfig,
                            aiClient = app.aiDesignerClient,
                            onOpenSettings = { currentTab = WidgetXDestination.SETTINGS },
                            onEditInBuilder = { spec ->
                                pendingBuilderSpec = spec
                                currentTab = WidgetXDestination.CREATE
                            },
                            onSaveSpec = saveSpecToRoom,
                            onPinSpec = pinTemplate,
                        )

                        WidgetXDestination.MY_WIDGETS -> MyWidgetsScreen(
                            favoriteIds = settings.favoriteTemplateIds,
                            savedWidgets = savedWidgets,
                            activeInstances = activeInstances,
                            runtimeData = runtimeData,
                            onRemoveFavorite = { id -> scope.launch { app.preferences.toggleFavorite(id) } },
                            onRefreshAllWidgets = refreshAllWidgets,
                            onReconfigureInstance = { appWidgetId ->
                                val cfgIntent = Intent(app, WidgetConfigureActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                }
                                app.startActivity(cfgIntent)
                            },
                            onEditSavedWidget = { spec ->
                                pendingBuilderSpec = spec
                                currentTab = WidgetXDestination.CREATE
                            },
                            onDuplicateSavedWidget = { spec ->
                                val copy = spec.copy(
                                    id = WidgetBuilderController.newWidgetId(),
                                    name = "${spec.name.take(50)} Copy",
                                    isBuiltIn = false,
                                )
                                saveSpecToRoom(copy)
                            },
                            onDeleteSavedWidget = { entity ->
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        app.database.widgetDao().deleteWidget(entity)
                                    }
                                    snackbarHostState.showSnackbar("Deleted \"${entity.name}\".")
                                }
                            },
                            onChangeCollection = { widgetId, collection ->
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        app.database.widgetDao().updateCollection(widgetId, collection)
                                    }
                                }
                            },
                            onExportSingleSpec = { spec ->
                                pendingExportJson = WidgetLibraryBackup.exportSingleSpec(spec)
                                val safeName = spec.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "widget" }
                                exportSingleLauncher.launch("widgetx_${safeName}.json")
                            },
                            onImportSingleSpec = {
                                importSingleLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onBackupLibrary = {
                                backupLauncher.launch("widgetx_backup.json")
                            },
                            onRestoreLibrary = {
                                restoreLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onPinSavedWidget = pinTemplate,
                            onExploreClick = { currentTab = WidgetXDestination.EXPLORE },
                        )

                        WidgetXDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            aiConfig = aiConfig,
                            weatherState = weatherState,
                            marketState = marketState,
                            autoLocationEnabled = autoLocationEnabled,
                            runtimeData = runtimeData,
                            onThemeModeChange = { scope.launch { app.preferences.setThemeMode(it) } },
                            onAccentChange = { scope.launch { app.preferences.setAccentPreset(it) } },
                            onDefaultSizeChange = { scope.launch { app.preferences.setDefaultWidgetSize(it) } },
                            onRefreshIntervalChange = { mins ->
                                scope.launch {
                                    app.preferences.setRefreshIntervalMinutes(mins)
                                    WidgetRefreshWorker.schedule(app, mins)
                                }
                            },
                            onSaveAiConfig = { provider, endpoint, model, newKey ->
                                app.aiCredentialStore.saveSettings(provider, endpoint, model)
                                if (!newKey.isNullOrBlank()) {
                                    app.aiCredentialStore.saveApiKey(newKey)
                                }
                                aiConfig = app.aiCredentialStore.loadConfig()
                                scope.launch {
                                    snackbarHostState.showSnackbar("AI configuration saved securely.")
                                }
                            },
                            onClearAiKey = {
                                app.aiCredentialStore.clearApiKey()
                                aiConfig = app.aiCredentialStore.loadConfig()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Stored API key cleared.")
                                }
                            },
                            onUseDeviceLocation = {
                                if (com.widgetx.data.system.DeviceLocationHelper.hasFineLocationPermission(app)) {
                                    syncFromDeviceGps(true)
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                        )
                                    )
                                }
                            },
                            onToggleAutoLocation = { enabled ->
                                if (enabled && !com.widgetx.data.system.DeviceLocationHelper.hasAnyLocationPermission(app)) {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                        )
                                    )
                                } else {
                                    app.externalDataCache.setAutoLocationEnabled(enabled)
                                    autoLocationEnabled = enabled
                                    if (enabled) syncFromDeviceGps(false)
                                }
                            },
                            onSyncWeatherCity = { city ->
                                scope.launch {
                                    app.externalDataCache.setAutoLocationEnabled(false)
                                    autoLocationEnabled = false
                                    weatherState = com.widgetx.data.model.DataFeedState.Loading
                                    weatherState = app.weatherProvider.configureCityAndFetch(city)
                                    onRefreshTelemetry()
                                    WidgetXGlanceWidget.updateAll(app)
                                }
                            },
                            onRefreshWeather = {
                                scope.launch {
                                    weatherState = com.widgetx.data.model.DataFeedState.Loading
                                    weatherState = app.weatherProvider.fetchForConfiguredLocation()
                                    onRefreshTelemetry()
                                    WidgetXGlanceWidget.updateAll(app)
                                }
                            },
                            onRefreshMarkets = {
                                scope.launch {
                                    marketState = com.widgetx.data.model.DataFeedState.Loading
                                    marketState = app.marketProvider.refreshMarkets()
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CyberBottomBar(
    current: WidgetXDestination,
    onSelect: (WidgetXDestination) -> Unit,
) {
    val colors = WidgetXThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WidgetXDestination.entries.forEach { dest ->
            val selected = dest == current
            val tint = if (selected) colors.accentPrimary else colors.textSecondary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) colors.accentPrimary.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(dest) }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = dest.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
