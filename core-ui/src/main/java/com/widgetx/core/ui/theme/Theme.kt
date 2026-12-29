package com.widgetx.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class WidgetXExtendedColors(
    val isDark: Boolean,
    val backgroundStart: Color,
    val backgroundEnd: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val statusGood: Color,
    val statusWarn: Color,
    val statusError: Color,
)

val LocalWidgetXColors = staticCompositionLocalOf {
    WidgetXExtendedColors(
        isDark = true,
        backgroundStart = WidgetXPalette.VoidBlack,
        backgroundEnd = WidgetXPalette.DeepSpace,
        glassSurface = WidgetXPalette.GlassDark,
        glassBorder = WidgetXPalette.BorderDark,
        accentPrimary = WidgetXPalette.NeonCyan,
        accentSecondary = WidgetXPalette.CyberViolet,
        textPrimary = WidgetXPalette.TextPrimaryDark,
        textSecondary = WidgetXPalette.TextSecondaryDark,
        statusGood = WidgetXPalette.NeonEmerald,
        statusWarn = WidgetXPalette.SignalAmber,
        statusError = WidgetXPalette.SignalRose,
    )
}

object WidgetXThemeTokens {
    val colors: WidgetXExtendedColors
        @Composable get() = LocalWidgetXColors.current
}

@Composable
fun WidgetXTheme(
    darkTheme: Boolean = true,
    accentPrimary: Color = WidgetXPalette.NeonCyan,
    accentSecondary: Color = WidgetXPalette.CyberViolet,
    content: @Composable () -> Unit,
) {
    val extended = if (darkTheme) {
        WidgetXExtendedColors(
            isDark = true,
            backgroundStart = WidgetXPalette.VoidBlack,
            backgroundEnd = Color(0xFF0E091E),
            glassSurface = WidgetXPalette.GlassDark,
            glassBorder = accentPrimary.copy(alpha = 0.34f),
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
            textPrimary = WidgetXPalette.TextPrimaryDark,
            textSecondary = WidgetXPalette.TextSecondaryDark,
            statusGood = WidgetXPalette.NeonEmerald,
            statusWarn = WidgetXPalette.SignalAmber,
            statusError = WidgetXPalette.SignalRose,
        )
    } else {
        WidgetXExtendedColors(
            isDark = false,
            backgroundStart = WidgetXPalette.FrostWhite,
            backgroundEnd = Color(0xFFE9EEFA),
            glassSurface = WidgetXPalette.GlassLight,
            glassBorder = accentSecondary.copy(alpha = 0.25f),
            accentPrimary = if (accentPrimary == WidgetXPalette.NeonCyan) Color(0xFF007EA7) else accentPrimary,
            accentSecondary = accentSecondary,
            textPrimary = WidgetXPalette.TextPrimaryLight,
            textSecondary = WidgetXPalette.TextSecondaryLight,
            statusGood = Color(0xFF059669),
            statusWarn = Color(0xFFD97706),
            statusError = Color(0xFFE11D48),
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = extended.accentPrimary,
            secondary = extended.accentSecondary,
            tertiary = WidgetXPalette.ElectricBlue,
            background = WidgetXPalette.VoidBlack,
            surface = WidgetXPalette.ObsidianSurface,
            onPrimary = Color(0xFF04070D),
            onSecondary = Color.White,
            onBackground = extended.textPrimary,
            onSurface = extended.textPrimary,
            onSurfaceVariant = extended.textSecondary,
        )
    } else {
        lightColorScheme(
            primary = extended.accentPrimary,
            secondary = extended.accentSecondary,
            tertiary = WidgetXPalette.ElectricBlue,
            background = WidgetXPalette.FrostWhite,
            surface = WidgetXPalette.MistSurface,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = extended.textPrimary,
            onSurface = extended.textPrimary,
            onSurfaceVariant = extended.textSecondary,
        )
    }

    CompositionLocalProvider(LocalWidgetXColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WidgetXTypography,
            content = content,
        )
    }
}
