package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PharmlyDarkColorScheme = darkColorScheme(
  primary = DarkEmeraldPrimary,
  onPrimary = DarkOnEmeraldPrimary,
  primaryContainer = DarkEmeraldContainer,
  onPrimaryContainer = DarkOnEmeraldContainer,
  secondary = ClinicalTeal,
  onSecondary = OnClinicalTeal,
  secondaryContainer = OnClinicalTealContainer,
  onSecondaryContainer = ClinicalTealContainer,
  tertiary = WarmAmber,
  onTertiary = CardWhite,
  tertiaryContainer = OnWarmAmberContainer,
  onTertiaryContainer = WarmAmberContainer,
  error = AlertCrimson,
  onError = OnAlertCrimson,
  errorContainer = OnAlertCrimsonContainer,
  onErrorContainer = AlertCrimsonContainer,
  background = DarkCanvas,
  onBackground = DarkInk,
  surface = DarkSurface,
  onSurface = DarkInk,
  surfaceVariant = DarkSurfaceHigh,
  onSurfaceVariant = DarkInkMuted,
  outline = DarkOutline,
  outlineVariant = DarkSurfaceHigh,
)

private val PharmlyLightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = OnEmeraldPrimary,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = ClinicalTeal,
  onSecondary = OnClinicalTeal,
  secondaryContainer = ClinicalTealContainer,
  onSecondaryContainer = OnClinicalTealContainer,
  tertiary = WarmAmber,
  onTertiary = CardWhite,
  tertiaryContainer = WarmAmberContainer,
  onTertiaryContainer = OnWarmAmberContainer,
  error = AlertCrimson,
  onError = OnAlertCrimson,
  errorContainer = AlertCrimsonContainer,
  onErrorContainer = OnAlertCrimsonContainer,
  background = CanvasLight,
  onBackground = InkForest,
  surface = CardWhite,
  onSurface = InkForest,
  surfaceVariant = SurfaceLow,
  onSurfaceVariant = InkMuted,
  outline = OutlineHairline,
  outlineVariant = OutlineSubtle,
)

val PharmlyShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PharmlyTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) PharmlyDarkColorScheme else PharmlyLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = PharmlyTypography,
    shapes = PharmlyShapes,
    content = content,
  )
}
