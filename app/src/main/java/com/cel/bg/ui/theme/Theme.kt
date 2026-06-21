package com.cel.bg.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.cel.bg.domain.ThemeMode

private val LightColors = lightColorScheme(
    primary = CelColors.AccentLight,
    onPrimary = Color.White,
    primaryContainer = CelColors.AccentMutedLight,
    onPrimaryContainer = CelColors.AccentLight,
    secondary = CelColors.SuccessLight,
    onSecondary = Color.White,
    background = CelColors.BgBaseLight,
    onBackground = CelColors.TextPrimaryLight,
    surface = CelColors.BgSurfaceLight,
    onSurface = CelColors.TextPrimaryLight,
    onSurfaceVariant = CelColors.TextSecondaryLight,
    outline = CelColors.GlassBorderLight,
    error = CelColors.ErrorLight,
    tertiary = CelColors.WarningLight,
    surfaceVariant = Color(0xFFF2F2F7),
)

private val DarkColors = darkColorScheme(
    primary = CelColors.AccentDark,
    onPrimary = Color.White,
    primaryContainer = CelColors.AccentMutedDark,
    onPrimaryContainer = CelColors.AccentDark,
    secondary = CelColors.SuccessDark,
    onSecondary = Color.White,
    background = CelColors.BgBaseDark,
    onBackground = CelColors.TextPrimaryDark,
    surface = CelColors.BgSurfaceDark,
    onSurface = CelColors.TextPrimaryDark,
    onSurfaceVariant = CelColors.TextSecondaryDark,
    outline = CelColors.GlassBorderDark,
    error = CelColors.ErrorLight,
    tertiary = CelColors.WarningLight,
    surfaceVariant = CelColors.BgElevatedDark,
)

@Composable
fun CelTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = rememberCelTypography(),
        shapes = CelShapes,
        content = content,
    )
}
