package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PlantVisionLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CreamElevated,
    primaryContainer = Mint,
    onPrimaryContainer = ForestGreen,
    secondary = SageGreen,
    onSecondary = ForestGreenDeep,
    secondaryContainer = MintSoft,
    onSecondaryContainer = ForestGreen,
    tertiary = Sunlight,
    onTertiary = Charcoal,
    tertiaryContainer = SunlightSoft,
    onTertiaryContainer = SunlightDeep,
    error = Coral,
    onError = Color.White,
    errorContainer = CoralSoft,
    onErrorContainer = CoralDeep,
    background = Cream,
    onBackground = Charcoal,
    surface = CreamElevated,
    onSurface = Charcoal,
    surfaceVariant = CreamMuted,
    onSurfaceVariant = CharcoalMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamElevated,
    surfaceContainer = Cream,
    surfaceContainerHigh = CreamMuted,
    surfaceContainerHighest = MintSoft,
    outline = Earth,
    outlineVariant = Color(0xFFDDD8C6)
)

private val PlantVisionDarkColorScheme = darkColorScheme(
    primary = SageGreen,
    onPrimary = ForestGreenDeep,
    primaryContainer = ForestGreen,
    onPrimaryContainer = Mint,
    secondary = Earth,
    onSecondary = CharcoalSurface,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = Cream,
    tertiary = Sunlight,
    onTertiary = CharcoalSurface,
    tertiaryContainer = Color(0xFF42361D),
    onTertiaryContainer = SunlightSoft,
    error = Coral,
    onError = CharcoalSurface,
    errorContainer = Color(0xFF4D2B27),
    onErrorContainer = CoralSoft,
    background = CharcoalSurface,
    onBackground = Cream,
    surface = Charcoal,
    onSurface = Cream,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = Color(0xFFB5C2BA),
    outline = Color(0xFF56635C),
    outlineVariant = Color(0xFF39443F)
)

val PlantVisionShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PlantVisionTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PlantVisionDarkColorScheme else PlantVisionLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PlantVisionTypography,
        shapes = PlantVisionShapes,
        content = content
    )
}
