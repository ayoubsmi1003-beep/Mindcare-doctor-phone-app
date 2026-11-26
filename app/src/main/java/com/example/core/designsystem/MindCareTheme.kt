package com.example.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MindCareLightScheme = lightColorScheme(
  primary = MindCarePalette.Brand600,
  onPrimary = MindCarePalette.CardPure,
  primaryContainer = MindCarePalette.Brand100,
  onPrimaryContainer = MindCarePalette.Brand800,
  secondary = MindCarePalette.IndigoPrimary,
  onSecondary = MindCarePalette.CardPure,
  secondaryContainer = MindCarePalette.IndigoSoft,
  onSecondaryContainer = MindCarePalette.Ink900,
  tertiary = MindCarePalette.CyanAqua,
  onTertiary = MindCarePalette.CardPure,
  tertiaryContainer = MindCarePalette.CyanSoft,
  onTertiaryContainer = MindCarePalette.Ink900,
  background = MindCarePalette.Canvas,
  onBackground = MindCarePalette.Ink900,
  surface = MindCarePalette.Card,
  onSurface = MindCarePalette.Ink900,
  surfaceVariant = MindCarePalette.Sunken,
  onSurfaceVariant = MindCarePalette.Ink500,
  outline = MindCarePalette.Border,
  outlineVariant = MindCarePalette.Divider,
  error = MindCarePalette.Critical,
  onError = MindCarePalette.CardPure,
  errorContainer = MindCarePalette.CriticalBg,
  onErrorContainer = MindCarePalette.Critical,
)

val MindCareShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MindCareTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = MindCareLightScheme,
    typography = MindCareTypography,
    shapes = MindCareShapes,
    content = content,
  )
}
