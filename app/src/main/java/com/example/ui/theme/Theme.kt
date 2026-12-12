package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class WaterSortExtendedColors(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val textMuted: Color,
    val tubeRim: Color,
    val tubeInner: Color,
    val tubeHighlight: Color,
    val tubeShadow: Color,
    val starGold: Color,
    val completedRim: Color,
    val successAccent: Color,
    val warningAccent: Color,
    val isDark: Boolean
)

val DarkWaterSortExtendedColors = WaterSortExtendedColors(
    bgTop = MidnightBgTop,
    bgMid = MidnightBgMid,
    bgBottom = MidnightBgBottom,
    glowPrimary = MidnightGlowCyan,
    glowSecondary = MidnightGlowViolet,
    glassSurface = DarkSurface,
    glassSurfaceElevated = DarkSurfaceElevated,
    glassBorder = DarkSurfaceBorder,
    textMuted = DarkOnSurfaceMuted,
    tubeRim = DarkGlassRim,
    tubeInner = DarkGlassInner,
    tubeHighlight = DarkGlassHighlight,
    tubeShadow = DarkGlassShadow,
    starGold = GoldStar,
    completedRim = GoldRim,
    successAccent = AccentEmerald,
    warningAccent = AccentAmber,
    isDark = true
)

val LightWaterSortExtendedColors = WaterSortExtendedColors(
    bgTop = DaylightBgTop,
    bgMid = DaylightBgMid,
    bgBottom = DaylightBgBottom,
    glowPrimary = DaylightGlowCyan,
    glowSecondary = DaylightGlowViolet,
    glassSurface = LightSurface,
    glassSurfaceElevated = LightSurfaceElevated,
    glassBorder = LightSurfaceBorder,
    textMuted = LightOnSurfaceMuted,
    tubeRim = LightGlassRim,
    tubeInner = LightGlassInner,
    tubeHighlight = LightGlassHighlight,
    tubeShadow = LightGlassShadow,
    starGold = GoldStar,
    completedRim = AccentAmber,
    successAccent = AccentEmerald,
    warningAccent = AccentAmber,
    isDark = false
)

val LocalWaterSortColors = staticCompositionLocalOf { DarkWaterSortExtendedColors }

private val WaterSortDarkScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = MidnightBgTop,
    primaryContainer = Color(0xFF11354D),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = AccentAmber,
    onSecondary = MidnightBgTop,
    secondaryContainer = Color(0xFF3E3012),
    onSecondaryContainer = Color(0xFFFFEDBF),
    tertiary = AccentEmerald,
    onTertiary = MidnightBgTop,
    background = MidnightBgTop,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkSurfaceBorder,
    error = AccentCoral,
    onError = Color.White
)

private val WaterSortLightScheme = lightColorScheme(
    primary = AccentCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F6FC),
    onPrimaryContainer = Color(0xFF083344),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = DaylightBgTop,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightSurfaceBorder,
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun WaterSortTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WaterSortDarkScheme else WaterSortLightScheme
    val extendedColors = if (darkTheme) DarkWaterSortExtendedColors else LightWaterSortExtendedColors

    CompositionLocalProvider(LocalWaterSortColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaterSortTypography,
            content = content
        )
    }
}
