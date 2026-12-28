package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArielDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = SurfaceSelected,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = TextPrimary,
    tertiary = TacticalPurple,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = TextSecondary,
    outline = GlassStroke,
    outlineVariant = GlassStrokeBright,
    error = ThermalCritical,
    onError = ObsidianBlack
)

private val ArielShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArielGamingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArielDarkColorScheme,
        typography = ArielTypography,
        shapes = ArielShapes,
        content = content
    )
}
