package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NutriLevelLightScheme = lightColorScheme(
    primary = PrimaryAccent,
    onPrimary = Color.White,
    primaryContainer = SoftLavenderSurface,
    onPrimaryContainer = PrimaryText,
    secondary = SecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = SoftLavenderSurface,
    onSecondaryContainer = PrimaryText,
    tertiary = SuccessGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE8F8F0),
    onTertiaryContainer = PrimaryText,
    background = MainBackground,
    onBackground = PrimaryText,
    surface = SecondaryBackground,
    onSurface = PrimaryText,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = SecondaryBackground,
    surfaceContainerLow = MainBackground,
    surfaceContainer = SecondaryBackground,
    surfaceContainerHigh = SubtleSurface,
    surfaceContainerHighest = SoftLavenderSurface,
    outline = CardBorder,
    outlineVariant = CardBorder,
    error = ErrorRose,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF8C2D31)
)

val NutriLevelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun NutriLevelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NutriLevelLightScheme,
        typography = NutriLevelTypography,
        shapes = NutriLevelShapes,
        content = content
    )
}
