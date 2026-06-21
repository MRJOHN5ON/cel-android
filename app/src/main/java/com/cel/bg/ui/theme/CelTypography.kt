package com.cel.bg.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CelColors {
    val BgBaseLight = Color(0xFFF5F5F7)
    val BgSurfaceLight = Color(0xFFFFFFFF)
    val TextPrimaryLight = Color(0xFF1D1D1F)
    val TextSecondaryLight = Color(0xFF6E6E73)
    val TextMutedLight = Color(0xFF86868B)
    val AccentLight = Color(0xFF0071E3)
    val AccentHoverLight = Color(0xFF0077ED)
    val AccentGlowLight = Color(0x330071E3)
    val AccentMutedLight = Color(0x1A0071E3)
    val SuccessLight = Color(0xFF34C759)
    val WarningLight = Color(0xFFFF9500)
    val ErrorLight = Color(0xFFFF3B30)
    val GlassBorderLight = Color(0x14000000)
    val CheckerLight = Color(0xFFE8E8ED)
    val CheckerDark = Color(0xFFF5F5F7)
    val PurpleTint = Color(0x0A5E5CE6)

    val BgBaseDark = Color(0xFF000000)
    val BgSurfaceDark = Color(0xFF1C1C1E)
    val BgElevatedDark = Color(0xFF2C2C2E)
    val TextPrimaryDark = Color(0xFFF5F5F7)
    val TextSecondaryDark = Color(0xFFAEAEB2)
    val TextMutedDark = Color(0xFF8E8E93)
    val AccentDark = Color(0xFF0A84FF)
    val AccentHoverDark = Color(0xFF409CFF)
    val AccentGlowDark = Color(0x330A84FF)
    val AccentMutedDark = Color(0x1A0A84FF)
    val SuccessDark = Color(0xFF30D158)
    val GlassBorderDark = Color(0x14FFFFFF)
    val CheckerLightDark = Color(0xFF3A3A3C)
    val CheckerDarkDark = Color(0xFF2C2C2E)
}

private fun interFontFamily(context: Context): FontFamily {
    val assets = context.assets
    return FontFamily(
        Font("fonts/inter_regular.ttf", assets, FontWeight.Normal),
        Font("fonts/inter_medium.ttf", assets, FontWeight.Medium),
        Font("fonts/inter_semibold.ttf", assets, FontWeight.SemiBold),
        Font("fonts/inter_bold.ttf", assets, FontWeight.Bold),
    )
}

@Composable
fun rememberCelTypography(): Typography {
    val context = androidx.compose.ui.platform.LocalContext.current
    val fontFamily = remember(context) { interFontFamily(context) }
    return remember(fontFamily) { celMaterialTypography(fontFamily) }
}

private fun celMaterialTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.9).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp,
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.2).sp,
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.7.sp,
    ),
)

/** Semantic aliases used across screens. */
object CelTypography {
    val Wordmark @Composable get() = MaterialTheme.typography.titleMedium
    val HeroTitle @Composable get() = MaterialTheme.typography.headlineMedium
    val HeroSubtitle @Composable get() = MaterialTheme.typography.bodyMedium
    val SectionLabel @Composable get() = MaterialTheme.typography.labelSmall
    val ButtonLarge @Composable get() = MaterialTheme.typography.labelLarge
    val Pill @Composable get() = MaterialTheme.typography.labelMedium
}
