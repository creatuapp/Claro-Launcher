package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ContrastThemeMode
import com.example.data.preferences.IconSizePreset

private val WarmDaylightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = WarmSurface,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = WarmSurface,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = EmeraldTertiary,
    onTertiary = WarmSurface,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnContainer,
    error = AlertCrimson,
    onError = WarmSurface,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = AlertCrimson,
    background = WarmCanvas,
    onBackground = DeepNavyInk,
    surface = WarmSurface,
    onSurface = DeepNavyInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedNavyInk,
    outline = WarmOutline,
    outlineVariant = WarmOutlineStrong
)

private val ColorErrorDark = androidx.compose.ui.graphics.Color(0xFFFF8A80)
private val ColorErrorContainerDark = androidx.compose.ui.graphics.Color(0xFF5C1510)

private val HighContrastNightColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightCanvas,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightInk,
    secondary = NightSecondary,
    onSecondary = NightCanvas,
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = NightInk,
    tertiary = NightTertiary,
    onTertiary = NightCanvas,
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = NightInk,
    error = ColorErrorDark,
    onError = NightCanvas,
    errorContainer = ColorErrorContainerDark,
    onErrorContainer = NightInk,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightMutedInk,
    outline = NightOutline,
    outlineVariant = NightPrimary
)

private val YellowOnBlackColorScheme = darkColorScheme(
    primary = LowVisionYellow,
    onPrimary = LowVisionBlack,
    primaryContainer = LowVisionSurfaceVariant,
    onPrimaryContainer = LowVisionYellow,
    secondary = LowVisionCyan,
    onSecondary = LowVisionBlack,
    secondaryContainer = LowVisionSurfaceVariant,
    onSecondaryContainer = LowVisionCyan,
    tertiary = LowVisionGreen,
    onTertiary = LowVisionBlack,
    tertiaryContainer = LowVisionSurfaceVariant,
    onTertiaryContainer = LowVisionGreen,
    error = LowVisionYellow,
    onError = LowVisionBlack,
    errorContainer = LowVisionSurfaceVariant,
    onErrorContainer = LowVisionYellow,
    background = LowVisionCanvas,
    onBackground = LowVisionWhite,
    surface = LowVisionSurface,
    onSurface = LowVisionWhite,
    surfaceVariant = LowVisionSurfaceVariant,
    onSurfaceVariant = LowVisionYellow,
    outline = LowVisionYellow,
    outlineVariant = LowVisionWhite
)

val ClaroHogarShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalContrastMode = staticCompositionLocalOf { ContrastThemeMode.WARM_DAYLIGHT }
val LocalIconPreset = staticCompositionLocalOf { IconSizePreset.EXTRA_LARGE }

@Composable
fun ClaroHogarTheme(
    contrastMode: ContrastThemeMode = ContrastThemeMode.WARM_DAYLIGHT,
    iconSizePreset: IconSizePreset = IconSizePreset.EXTRA_LARGE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (contrastMode) {
        ContrastThemeMode.WARM_DAYLIGHT -> WarmDaylightColorScheme
        ContrastThemeMode.HIGH_CONTRAST_DARK -> HighContrastNightColorScheme
        ContrastThemeMode.YELLOW_ON_BLACK -> YellowOnBlackColorScheme
    }

    val textScale = when (iconSizePreset) {
        IconSizePreset.LARGE -> 0.96f
        IconSizePreset.EXTRA_LARGE -> 1.04f
        IconSizePreset.JUMBO -> 1.16f
    }

    CompositionLocalProvider(
        LocalContrastMode provides contrastMode,
        LocalIconPreset provides iconSizePreset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAccessibleTypography(textScale),
            shapes = ClaroHogarShapes,
            content = content
        )
    }
}
