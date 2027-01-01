package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

@Immutable
data class DuskroomColors(
    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val success: Color,
    val danger: Color,
    val warning: Color,
    val isDark: Boolean
)

private val DarkDuskColors = DuskroomColors(
    background = DuskDarkBackground,
    surface = DuskDarkSurface,
    surfaceSecondary = DuskDarkSurfaceSecondary,
    surfaceElevated = DuskDarkSurfaceElevated,
    textPrimary = DuskDarkTextPrimary,
    textSecondary = DuskDarkTextSecondary,
    textMuted = DuskDarkTextMuted,
    accent = DuskDarkAccent,
    onAccent = DuskDarkAccentDark,
    border = DuskDarkBorder,
    glassSurface = DuskGlassSurfaceDark,
    glassBorder = DuskGlassBorderDark,
    success = DuskSuccess,
    danger = DuskDanger,
    warning = DuskWarning,
    isDark = true
)

private val LightDuskColors = DuskroomColors(
    background = DuskLightBackground,
    surface = DuskLightSurface,
    surfaceSecondary = DuskLightSurfaceSecondary,
    surfaceElevated = DuskLightSurfaceElevated,
    textPrimary = DuskLightTextPrimary,
    textSecondary = DuskLightTextSecondary,
    textMuted = DuskLightTextMuted,
    accent = DuskLightAccent,
    onAccent = Color.White,
    border = DuskLightBorder,
    glassSurface = Color(0xD9FFFFFF),
    glassBorder = Color(0x1F191919),
    success = Color(0xFF5D7A59),
    danger = Color(0xFFA8524B),
    warning = Color(0xFF9C7B3A),
    isDark = false
)

private val DuskDarkScheme = darkColorScheme(
    primary = DuskDarkAccent,
    onPrimary = DuskDarkAccentDark,
    primaryContainer = DuskDarkSurfaceElevated,
    onPrimaryContainer = DuskDarkAccent,
    secondary = DuskDarkTextSecondary,
    onSecondary = DuskDarkBackground,
    secondaryContainer = DuskDarkSurfaceSecondary,
    onSecondaryContainer = DuskDarkTextPrimary,
    background = DuskDarkBackground,
    onBackground = DuskDarkTextPrimary,
    surface = DuskDarkSurface,
    onSurface = DuskDarkTextPrimary,
    surfaceVariant = DuskDarkSurfaceSecondary,
    onSurfaceVariant = DuskDarkTextSecondary,
    surfaceContainerLowest = DuskDarkBackground,
    surfaceContainerLow = DuskDarkSurface,
    surfaceContainer = DuskDarkSurfaceSecondary,
    surfaceContainerHigh = DuskDarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF333333),
    outline = DuskDarkBorder,
    outlineVariant = Color(0xFF242424),
    error = DuskDanger,
    onError = DuskDarkBackground
)

private val DuskLightScheme = lightColorScheme(
    primary = DuskLightAccent,
    onPrimary = Color.White,
    primaryContainer = DuskLightSurfaceSecondary,
    onPrimaryContainer = DuskLightAccent,
    secondary = DuskLightTextSecondary,
    onSecondary = Color.White,
    secondaryContainer = DuskLightSurfaceSecondary,
    onSecondaryContainer = DuskLightTextPrimary,
    background = DuskLightBackground,
    onBackground = DuskLightTextPrimary,
    surface = DuskLightSurface,
    onSurface = DuskLightTextPrimary,
    surfaceVariant = DuskLightSurfaceSecondary,
    onSurfaceVariant = DuskLightTextSecondary,
    surfaceContainerLowest = DuskLightSurface,
    surfaceContainerLow = DuskLightBackground,
    surfaceContainer = DuskLightSurfaceSecondary,
    surfaceContainerHigh = DuskLightSurfaceElevated,
    surfaceContainerHighest = Color(0xFFDAD8D1),
    outline = DuskLightBorder,
    outlineVariant = Color(0xFFE5E4DF),
    error = Color(0xFFA8524B),
    onError = Color.White
)

val DuskroomShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

val LocalDuskColors = staticCompositionLocalOf { DarkDuskColors }

object DuskTheme {
    val colors: DuskroomColors
        @Composable get() = LocalDuskColors.current
}

@Composable
fun DuskroomTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    forceDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = forceDark || when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val duskColors = if (useDark) DarkDuskColors else LightDuskColors
    val colorScheme = if (useDark) DuskDarkScheme else DuskLightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalDuskColors provides duskColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DuskroomTypography,
            shapes = DuskroomShapes,
            content = content
        )
    }
}
