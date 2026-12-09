package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NutriLevelDarkScheme = darkColorScheme(
    primary = SystemCyan,
    onPrimary = MidnightAbyss,
    primaryContainer = ElectricBlue.copy(alpha = 0.25f),
    onPrimaryContainer = TextPrimary,
    secondary = SubtleViolet,
    onSecondary = TextPrimary,
    secondaryContainer = SubtleViolet.copy(alpha = 0.22f),
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldVitality,
    onTertiary = MidnightAbyss,
    background = MidnightAbyss,
    onBackground = TextPrimary,
    surface = ObsidianNavy,
    onSurface = TextPrimary,
    surfaceVariant = HudSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightAbyss,
    surfaceContainerLow = ObsidianNavy,
    surfaceContainer = HudSurface,
    surfaceContainerHigh = HudSurfaceElevated,
    outline = HudBorder,
    outlineVariant = HudBorder.copy(alpha = 0.5f),
    error = CrimsonDanger,
    onError = TextPrimary
)

val NutriLevelShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NutriLevelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NutriLevelDarkScheme,
        typography = NutriLevelTypography,
        shapes = NutriLevelShapes,
        content = content
    )
}
