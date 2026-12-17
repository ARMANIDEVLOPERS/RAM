package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SerpentDarkColorScheme =
  darkColorScheme(
    primary = SerpentEmerald,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianSurfaceBright,
    onPrimaryContainer = CyberCyan,
    secondary = CyberCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = IceWhite,
    tertiary = CoralPulse,
    onTertiary = IceWhite,
    tertiaryContainer = ObsidianSurfaceElevated,
    onTertiaryContainer = CoralGlow,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = MistSlate,
    outline = GlassBorder,
    outlineVariant = DimSlate,
    error = CoralPulse,
    onError = IceWhite,
  )

val SerpentShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun Serpent3DTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SerpentDarkColorScheme,
    typography = SerpentTypography,
    shapes = SerpentShapes,
    content = content,
  )
}
