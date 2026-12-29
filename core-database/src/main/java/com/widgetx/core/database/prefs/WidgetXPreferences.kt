package com.widgetx.core.database.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.widgetx.core.model.WidgetSizePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.widgetXDataStore by preferencesDataStore(name = "widgetx_preferences")

enum class ThemeMode(val label: String) {
    DARK("Cyberpunk Dark"),
    LIGHT("Clean Light"),
    SYSTEM("System"),
}

enum class AccentPreset(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    ELECTRIC_CYAN("Electric Cyan", 0xFF00E5FF, 0xFF8B5CF6),
    VIOLET_PULSE("Violet Pulse", 0xFFA855F7, 0xFF2979FF),
    HYPER_BLUE("Hyper Blue", 0xFF2979FF, 0xFF00E5FF),
    NEON_EMERALD("Neon Emerald", 0xFF10B981, 0xFF06B6D4),
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.ELECTRIC_CYAN,
    val defaultWidgetSize: WidgetSizePreset = WidgetSizePreset.MEDIUM,
    val refreshIntervalMinutes: Int = 30,
    val favoriteTemplateIds: Set<String> = emptySet(),
)

class WidgetXPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DEFAULT_WIDGET_SIZE = stringPreferencesKey("default_widget_size")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_minutes")
        val FAVORITES = stringSetPreferencesKey("favorite_template_ids")
    }

    val settings: Flow<UserSettings> = context.widgetXDataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.ELECTRIC_CYAN,
            defaultWidgetSize = prefs[Keys.DEFAULT_WIDGET_SIZE]?.let { runCatching { WidgetSizePreset.valueOf(it) }.getOrNull() }
                ?: WidgetSizePreset.MEDIUM,
            refreshIntervalMinutes = prefs[Keys.REFRESH_INTERVAL] ?: 30,
            favoriteTemplateIds = prefs[Keys.FAVORITES] ?: emptySet(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.widgetXDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.widgetXDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setDefaultWidgetSize(size: WidgetSizePreset) {
        context.widgetXDataStore.edit { it[Keys.DEFAULT_WIDGET_SIZE] = size.name }
    }

    suspend fun setRefreshIntervalMinutes(minutes: Int) {
        context.widgetXDataStore.edit { it[Keys.REFRESH_INTERVAL] = minutes.coerceIn(15, 240) }
    }

    suspend fun toggleFavorite(templateId: String) {
        context.widgetXDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(templateId)) current.remove(templateId)
            prefs[Keys.FAVORITES] = current
        }
    }

    suspend fun mergeFavorites(templateIds: Set<String>) {
        if (templateIds.isEmpty()) return
        context.widgetXDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES]?.toMutableSet() ?: mutableSetOf()
            current.addAll(templateIds)
            prefs[Keys.FAVORITES] = current
        }
    }
}
