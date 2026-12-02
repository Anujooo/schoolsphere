package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SchoolSphereLightScheme = lightColorScheme(
    primary = SkyBluePrimary,
    onPrimary = Color.White,
    primaryContainer = SkyBlueContainer,
    onPrimaryContainer = DeepIndigoText,
    secondary = LeafGreenPrimary,
    onSecondary = Color.White,
    secondaryContainer = LeafGreenContainer,
    onSecondaryContainer = DeepIndigoText,
    tertiary = SunshineYellow,
    onTertiary = DeepIndigoText,
    tertiaryContainer = SunshineYellowContainer,
    onTertiaryContainer = DeepIndigoText,
    error = CoralAccent,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = DeepIndigoText,
    background = WarmCanvasLight,
    onBackground = DeepIndigoText,
    surface = CardSurfaceLight,
    onSurface = DeepIndigoText,
    surfaceVariant = SoftTintLight,
    onSurfaceVariant = DeepIndigoMuted,
    outline = DeepIndigoOutline,
    outlineVariant = Color(0xFFE5E0D5)
)

private val SchoolSphereDarkScheme = darkColorScheme(
    primary = SkyBlueDark,
    onPrimary = IndigoNightCanvas,
    primaryContainer = SkyBlueDarkContainer,
    onPrimaryContainer = SoftStarlightText,
    secondary = LeafGreenDark,
    onSecondary = IndigoNightCanvas,
    secondaryContainer = LeafGreenDarkContainer,
    onSecondaryContainer = SoftStarlightText,
    tertiary = SunshineYellowDark,
    onTertiary = IndigoNightCanvas,
    tertiaryContainer = SunshineYellowDarkContainer,
    onTertiaryContainer = SoftStarlightText,
    error = CoralDark,
    onError = IndigoNightCanvas,
    errorContainer = CoralDarkContainer,
    onErrorContainer = SoftStarlightText,
    background = IndigoNightCanvas,
    onBackground = SoftStarlightText,
    surface = IndigoNightSurface,
    onSurface = SoftStarlightText,
    surfaceVariant = IndigoNightVariant,
    onSurfaceVariant = SoftStarlightMuted,
    outline = IndigoNightOutline,
    outlineVariant = Color(0xFF24325B)
)

val SchoolSphereShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SchoolSphereTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SchoolSphereDarkScheme else SchoolSphereLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SchoolSphereShapes,
        content = content
    )
}
