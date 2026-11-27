package com.example.nando.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NandoDarkColorScheme = darkColorScheme(
    primary = NandoColors.ElectricCyan,
    onPrimary = NandoColors.DeepSpace,
    primaryContainer = NandoColors.PanelElevated,
    onPrimaryContainer = NandoColors.TextPrimary,
    secondary = NandoColors.NeonAzure,
    onSecondary = NandoColors.DeepSpace,
    secondaryContainer = NandoColors.PanelSurface,
    onSecondaryContainer = NandoColors.TextSecondary,
    tertiary = NandoColors.HologramTeal,
    onTertiary = NandoColors.DeepSpace,
    background = NandoColors.DeepSpace,
    onBackground = NandoColors.TextPrimary,
    surface = NandoColors.MidnightNavy,
    onSurface = NandoColors.TextPrimary,
    surfaceVariant = NandoColors.PanelSurface,
    onSurfaceVariant = NandoColors.TextSecondary,
    outline = NandoColors.HudBorder,
    outlineVariant = NandoColors.HudBorderBright,
    error = NandoColors.StatusAlert,
    onError = NandoColors.DeepSpace
)

val NandoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun NandoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NandoDarkColorScheme,
        typography = NandoTypography,
        shapes = NandoShapes,
        content = content
    )
}
