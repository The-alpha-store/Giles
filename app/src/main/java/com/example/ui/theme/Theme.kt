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
data class OrbynExtendedColors(
    val emeraldPulse: Color,
    val electricViolet: Color,
    val cobaltBlue: Color,
    val cyanPulse: Color,
    val amberWarning: Color,
    val dangerRed: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val glassSurface: Color,
    val ambientGlow: Color,
    val navSurface: Color,
    val isDark: Boolean,
)

private val DarkExtended = OrbynExtendedColors(
    emeraldPulse = EmeraldPulse,
    electricViolet = CosmicViolet,
    cobaltBlue = ElectricCobalt,
    cyanPulse = CyanPulse,
    amberWarning = SolarAmber,
    dangerRed = CrimsonCoral,
    borderSubtle = HairlineEmerald,
    borderStrong = HairlineStrong,
    glassSurface = Color(0xCC101B16),
    ambientGlow = Color(0xFF0E4D31),
    navSurface = Color(0xF008100C),
    isDark = true,
)

private val LightExtended = OrbynExtendedColors(
    emeraldPulse = Color(0xFF059669),
    electricViolet = Color(0xFF6D28D9),
    cobaltBlue = Color(0xFF2563EB),
    cyanPulse = Color(0xFF0891B2),
    amberWarning = Color(0xFFD97706),
    dangerRed = Color(0xFFDC2626),
    borderSubtle = LightBorder,
    borderStrong = Color(0xFF9EB9AB),
    glassSurface = Color(0xEEFFFFFF),
    ambientGlow = Color(0xFFB7EAD2),
    navSurface = Color(0xF5FFFFFF),
    isDark = false,
)

val LocalOrbynColors = staticCompositionLocalOf { DarkExtended }

object OrbynThemeTokens {
    val colors: OrbynExtendedColors
        @Composable get() = LocalOrbynColors.current
}

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPulse,
    onPrimary = Color(0xFF042415),
    primaryContainer = EmeraldGlowSoft,
    onPrimaryContainer = EmeraldPulse,
    secondary = CosmicViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2A1D4D),
    onSecondaryContainer = Color(0xFFDCCEFF),
    tertiary = CyanPulse,
    onTertiary = Color(0xFF04252C),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianVoid,
    onSurface = TextPrimaryDark,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianLow,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianHigh,
    surfaceContainerHighest = ObsidianHighest,
    onSurfaceVariant = TextSecondaryDark,
    outline = HairlineStrong,
    outlineVariant = HairlineEmerald,
    error = CrimsonCoral,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightCanvas,
    onSurface = TextPrimaryLight,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightLow,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightHigh,
    surfaceContainerHighest = LightHighest,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    outlineVariant = Color(0xFFD2E2D9),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

@Composable
fun OrbynTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ext = if (darkTheme) DarkExtended else LightExtended
    CompositionLocalProvider(LocalOrbynColors provides ext) {
        MaterialTheme(
            colorScheme = scheme,
            typography = OrbynTypography,
            shapes = OrbynShapes,
            content = content,
        )
    }
}
