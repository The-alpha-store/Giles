package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand & Accent Tokens from ORBYN Design System
val ElectricViolet = Color(0xFF7657FF)
val CobaltBlue = Color(0xFF3478FF)
val CyanPulse = Color(0xFF32C8E8)
val DeepMidnight = Color(0xFF080B16)
val NavySurface = Color(0xFF101629)
val ElevatedSlate = Color(0xFF171D32)
val BorderIndigo = Color(0xFF252E48)
val TextIce = Color(0xFFF5F6FF)
val TextMutedSlate = Color(0xFF9BA6BF)

// Dark Color Scheme
val DarkPrimary = Color(0xFFC9BEFF)
val DarkOnPrimary = Color(0xFF2F009B)
val DarkPrimaryContainer = Color(0xFF7657FF)
val DarkOnPrimaryContainer = Color(0xFFFFFDFF)
val DarkSecondary = Color(0xFFB2C5FF)
val DarkOnSecondary = Color(0xFF002C72)
val DarkSecondaryContainer = Color(0xFF005FE5)
val DarkOnSecondaryContainer = Color(0xFFE2E7FF)
val DarkTertiary = Color(0xFF49D7F7)
val DarkOnTertiary = Color(0xFF003641)
val DarkTertiaryContainer = Color(0xFF008198)
val DarkOnTertiaryContainer = Color(0xFFFEFEFF)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF0C1225)
val DarkOnBackground = Color(0xFFDCE1FC)
val DarkSurface = Color(0xFF0C1225)
val DarkSurfaceDim = Color(0xFF0C1225)
val DarkSurfaceBright = Color(0xFF33384D)
val DarkSurfaceContainerLowest = Color(0xFF070D20)
val DarkSurfaceContainerLow = Color(0xFF151B2E)
val DarkSurfaceContainer = Color(0xFF191F32)
val DarkSurfaceContainerHigh = Color(0xFF23293D)
val DarkSurfaceContainerHighest = Color(0xFF2E3448)
val DarkOnSurface = Color(0xFFDCE1FC)
val DarkSurfaceVariant = Color(0xFF484555)
val DarkOnSurfaceVariant = Color(0xFFC9C4D8)
val DarkOutline = Color(0xFF938EA1)
val DarkOutlineVariant = Color(0xFF252E48)
val DarkInverseSurface = Color(0xFFDCE1FC)
val DarkInverseOnSurface = Color(0xFF2A3044)
val DarkInversePrimary = Color(0xFF5E3BE7)
val DarkWarning = Color(0xFFFFB95F)
val DarkOnWarning = Color(0xFF472A00)
val DarkWarningContainer = Color(0xFF653E00)
val DarkOnWarningContainer = Color(0xFFFFDDB8)
val DarkSuccess = Color(0xFF4EDEA3)
val DarkOnSuccess = Color(0xFF003824)
val DarkSuccessContainer = Color(0xFF005236)
val DarkOnSuccessContainer = Color(0xFF6FFBBE)

// Light Color Scheme
val LightPrimary = Color(0xFF5D39E5)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF7657FF)
val LightOnPrimaryContainer = Color(0xFFFFFDFF)
val LightSecondary = Color(0xFF0054CC)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFF226CF3)
val LightOnSecondaryContainer = Color(0xFFFEFCFF)
val LightTertiary = Color(0xFF006679)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFF008198)
val LightOnTertiaryContainer = Color(0xFFFEFEFF)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFFAF8FF)
val LightOnBackground = Color(0xFF151B2E)
val LightSurface = Color(0xFFFAF8FF)
val LightSurfaceDim = Color(0xFFD4D9F3)
val LightSurfaceBright = Color(0xFFFAF8FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF2F3FF)
val LightSurfaceContainer = Color(0xFFEBEDFF)
val LightSurfaceContainerHigh = Color(0xFFE3E7FF)
val LightSurfaceContainerHighest = Color(0xFFDCE1FC)
val LightOnSurface = Color(0xFF151B2E)
val LightSurfaceVariant = Color(0xFFE6DFF5)
val LightOnSurfaceVariant = Color(0xFF484555)
val LightOutline = Color(0xFF797587)
val LightOutlineVariant = Color(0xFFC9C4D8)
val LightInverseSurface = Color(0xFF2A3044)
val LightInverseOnSurface = Color(0xFFEFF0FF)
val LightInversePrimary = Color(0xFFC9BEFF)
val LightWarning = Color(0xFF855300)
val LightOnWarning = Color(0xFFFFFFFF)
val LightWarningContainer = Color(0xFFFFDDB8)
val LightOnWarningContainer = Color(0xFF2A1700)
val LightSuccess = Color(0xFF006C49)
val LightOnSuccess = Color(0xFFFFFFFF)
val LightSuccessContainer = Color(0xFF6FFBBE)
val LightOnSuccessContainer = Color(0xFF002113)

@Immutable
data class OrbynExtendedColors(
    val electricViolet: Color,
    val cobaltBlue: Color,
    val cyanPulse: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val navSurface: Color,
    val borderSubtle: Color,
    val mutedSlate: Color,
    val codeSurface: Color,
    val isDark: Boolean,
)

val DarkOrbynExtendedColors = OrbynExtendedColors(
    electricViolet = ElectricViolet,
    cobaltBlue = CobaltBlue,
    cyanPulse = CyanPulse,
    success = DarkSuccess,
    successContainer = DarkSuccessContainer,
    onSuccessContainer = DarkOnSuccessContainer,
    warning = DarkWarning,
    warningContainer = DarkWarningContainer,
    onWarningContainer = DarkOnWarningContainer,
    navSurface = NavySurface.copy(alpha = 0.94f),
    borderSubtle = BorderIndigo,
    mutedSlate = TextMutedSlate,
    codeSurface = DarkSurfaceContainerLowest,
    isDark = true,
)

val LightOrbynExtendedColors = OrbynExtendedColors(
    electricViolet = LightPrimary,
    cobaltBlue = LightSecondary,
    cyanPulse = LightTertiary,
    success = LightSuccess,
    successContainer = LightSuccessContainer,
    onSuccessContainer = LightOnSuccessContainer,
    warning = LightWarning,
    warningContainer = LightWarningContainer,
    onWarningContainer = LightOnWarningContainer,
    navSurface = LightSurfaceContainerLowest.copy(alpha = 0.95f),
    borderSubtle = LightOutlineVariant,
    mutedSlate = LightOnSurfaceVariant,
    codeSurface = LightSurfaceContainerLowest,
    isDark = false,
)

val LocalOrbynColors = staticCompositionLocalOf { DarkOrbynExtendedColors }
