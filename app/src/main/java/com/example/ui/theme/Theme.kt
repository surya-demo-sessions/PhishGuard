package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PhishGuardDarkColorScheme =
  darkColorScheme(
    primary = ElectricBlue,
    onPrimary = CyberNavyBg,
    primaryContainer = ElectricBlueDark,
    onPrimaryContainer = CyberTextPrimary,
    secondary = CyberIndigo,
    onSecondary = CyberTextPrimary,
    secondaryContainer = CyberIndigoDark,
    onSecondaryContainer = CyberTextPrimary,
    tertiary = RiskLow,
    onTertiary = CyberNavyBg,
    tertiaryContainer = RiskLowBg,
    onTertiaryContainer = RiskLow,
    background = CyberNavyBg,
    onBackground = CyberTextPrimary,
    surface = CyberSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = CyberTextSecondary,
    surfaceContainerLowest = CyberNavyBg,
    surfaceContainerLow = CyberSurface,
    surfaceContainer = CyberSurfaceElevated,
    surfaceContainerHigh = CyberSurfaceBright,
    surfaceContainerHighest = CyberBorder,
    outline = CyberBorder,
    outlineVariant = CyberBorder.copy(alpha = 0.6f),
    error = RiskHigh,
    onError = CyberTextPrimary,
    errorContainer = RiskHighBg,
    onErrorContainer = RiskHigh,
  )

private val PhishGuardShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PhishGuardTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = PhishGuardDarkColorScheme,
    typography = PhishGuardTypography,
    shapes = PhishGuardShapes,
    content = content,
  )
}
