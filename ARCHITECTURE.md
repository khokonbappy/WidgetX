# WIDGET X — Architecture, Status & Release Guide

**Version:** `1.0.0-rc1` (Phases 1–8 implemented & build-verified)
**Toolchain:** AGP `8.5.2`, Gradle `8.8`, Kotlin `2.0.21`, OpenJDK `21`, `compileSdk 35`, `minSdk 26`, R8 minify + resource shrink enabled for release.

## 12-Module Layout

| Module | Purpose |
| :--- | :--- |
| `:app` | Entry point (`WidgetXApp`, `MainActivity`, `WidgetConfigureActivity`), 6 navigation screens, SAF Import/Export & Backup/Restore launchers, `appwidget-provider` XML metadata. |
| `:core` | Versioned `@Serializable` `WidgetSpec` schema, strict `WidgetSpecValidator`, and `WidgetLibraryBackup` bundle encoder/validator. |
| `:core-ui` | Cyberpunk Dark & Clean Light Compose theme, bundled Orbitron & Rajdhani fonts, glassmorphism primitives, and live `WidgetPreviewRenderer`. |
| `:core-database` | DataStore `WidgetXPreferences` (theme, accent, size, refresh interval, favorites) and Room `WidgetXDatabase` (`saved_widgets`, `widget_instances`). |
| `:core-network` | Shared OkHttp `HttpClientProvider` (conservative timeouts, zero hardcoded keys). |
| `:data-integrations` | `SystemTelemetryProvider` (Battery, RAM, Storage, Network, Device Info) + keyless `OpenMeteoWeatherProvider`, `MarketFeedProvider` (Frankfurter FX + CoinGecko), `ExternalDataCache`, and `DataFeedState` (`Fresh`/`Stale`/`Error`/`Loading`/`NotConfigured`). |
| `:widget-engine` | `ComponentRegistry` (11 supported component types). |
| `:widget-library` | `BuiltInWidgetTemplates` (10 starter templates covering all 10 categories A–J with search & filtering). |
| `:widget-builder` | `BuilderHistoryState` (undo/redo), `WidgetBuilderController`, and `WidgetBuilderScreen` (Components / Style / Layout tabs + live preview). |
| `:ai-designer` | `AiCredentialStore` (`AndroidKeyStore` AES-256-GCM vault), `AiJsonExtractor`, and `HttpAiWidgetDesignerClient` (Gemini & OpenAI-compatible). |
| `:widget-renderer` | Native Jetpack Glance renderer (`WidgetXGlanceContent`), `WidgetRendererGate`, and `WidgetLaunchExtras`. |
| `:widget-host-integration` | `SmallWidgetReceiver` (2×2), `MediumWidgetReceiver` (4×2), `LargeWidgetReceiver` (4×4), `WidgetXGlanceWidget` (`SizeMode.Responsive`), `WidgetSpecResolver`, `WidgetRefreshAction`, `WidgetRefreshWorker`, and `WidgetPinHelper`. |

## Verified Build & Test Results

- **Unit tests:** 18/18 passed across 5 suites (`:core:test`, `:widget-builder:testDebugUnitTest`, `:ai-designer:testDebugUnitTest`, `:data-integrations:testDebugUnitTest`).
- **Android Lint (`:app:lintDebug`):** 0 errors, 0 fatal, 14 warnings (`UnusedAttribute`, `MonochromeLauncherIcon`, `HardcodedText`, `OldTargetApi`, `Overdraw`, `ObsoleteSdkInt`).
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk` (`20 MB`).
- **R8 Release APK (unsigned):** `app/build/outputs/apk/release/app-release-unsigned.apk` (`3.0 MB`).

## Real-Device Verification Checklist

Items below require a physical Android device or emulator (none attached in this build environment):

1. Install `app-debug.apk` (or sign `app-release-unsigned.apk` with your release keystore) and verify launch in Dark & Light modes.
2. Place **Small (2×2)**, **Medium (4×2)**, and **Large (4×4)** WIDGET X widgets on the launcher; confirm `WidgetConfigureActivity` opens and persists distinct designs per instance.
3. Resize widgets horizontally & vertically; tap a widget to verify deep-link navigation into the configured tab; tap `↻` to verify instant refresh.
4. Remove one widget instance and confirm the other instance remains intact and the deleted ID is cleaned from Room.
5. Configure a city in **Settings → Live Data Feeds**, confirm live Open-Meteo weather appears in previews & Home Screen widgets, then toggle Airplane mode to verify `(stale)` cache behavior.
6. Enter a Gemini or OpenAI-compatible key in **Settings → AI Configuration**, generate & modify a widget, then verify the key remains masked (`••••xxxx`) after app restart.
7. Export a single widget JSON, create a full backup, delete a design, restore the backup, and confirm R8 release serialization round-trips without `ClassNotFoundException`.
8. Optional future enhancements: Media `NotificationListenerService`, `CalendarContract` permission flow, and signing keystore configuration for Play/distribution.
