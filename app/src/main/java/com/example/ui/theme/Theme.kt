package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val InfokuColorScheme = darkColorScheme(
    primary = NeonPurpleBright,
    onPrimary = ObsidianBg,
    primaryContainer = NeonPurpleDeep,
    onPrimaryContainer = CrispWhite,
    secondary = ElectricBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = ElectricBlueDeep,
    onSecondaryContainer = CrispWhite,
    tertiary = CyberTeal,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = SlateMuted,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = CyberRose,
    onError = CrispWhite,
)

private val InfokuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun InfokuStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = InfokuColorScheme,
        typography = InfokuTypography,
        shapes = InfokuShapes,
        content = content,
    )
}
