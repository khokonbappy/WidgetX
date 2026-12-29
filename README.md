# WIDGET X

**Ultimate AI-Powered Android Widget Studio** — built with Kotlin, Jetpack Compose, Material 3, Jetpack Glance, Room, DataStore, WorkManager, OkHttp, and Kotlinx Serialization across 12 modular Gradle modules.

## Key Features
- **Cyberpunk Gaming Design System**: Dark Cyberpunk & Clean Light modes, bundled Orbitron + Rajdhani typography, 4 neon accent presets.
- **Widget Library (10 Categories)**: Clock & Time, Weather, Battery, Device Info, Network, Music, Productivity, Finance, Photo & Personal, and Gaming — with search, filters, and persisted favorites.
- **Real Home Screen Widgets (Jetpack Glance)**: Resizable & reconfigurable **Small (2×2)**, **Medium (4×2)**, and **Large (4×4)** widgets, independent per-instance Room settings, deep links, tap-to-refresh, periodic `WorkManager` updates, and in-app pinning.
- **Visual Widget Builder**: Add/remove/reorder components, live property editors, color swatches, border/radius/padding sliders, undo/redo history, duplication, and live Glance refresh on save.
- **AI Widget Designer**: Natural-language generation, regeneration, and modification via user-supplied Gemini or OpenAI-compatible API keys encrypted in `AndroidKeyStore` (AES-256-GCM). Every JSON spec is strictly validated via `WidgetSpecValidator`.
- **Live Data Integrations**: Real Android system telemetry (`BatteryManager`, `ActivityManager`, `StatFs`, `ConnectivityManager`) plus keyless Open-Meteo Weather, Frankfurter FX, and CoinGecko Crypto with honest `Fresh` / `Stale` / `Error` / `NotConfigured` states.
- **Personal Library & Backup**: Search, sort, collections, and zero-permission Android SAF JSON Import/Export & full Backup/Restore.

See [ARCHITECTURE.md](ARCHITECTURE.md) for module details and the real-device QA checklist.

## Build & CI

```bash
./gradlew :core:test :widget-builder:testDebugUnitTest :ai-designer:testDebugUnitTest :data-integrations:testDebugUnitTest
./gradlew :app:assembleDebug :app:assembleRelease
```

GitHub Actions (`.github/workflows/android-build.yml`) runs unit tests and builds both debug and release APKs on every push and via manual `workflow_dispatch`.
To produce a signed release APK automatically in CI, add these repository secrets:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`
