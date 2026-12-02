package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = DeepOceanPrimary,
    onPrimary = DeepOceanOnPrimary,
    primaryContainer = DeepOceanPrimaryContainer,
    onPrimaryContainer = DeepOceanOnPrimaryContainer,
    secondary = DeepAquaSecondary,
    onSecondary = DeepAquaOnSecondary,
    secondaryContainer = DeepAquaSecondaryContainer,
    onSecondaryContainer = DeepAquaOnSecondaryContainer,
    tertiary = DeepTealTertiary,
    onTertiary = DeepTealOnTertiary,
    tertiaryContainer = DeepTealTertiaryContainer,
    onTertiaryContainer = DeepTealOnTertiaryContainer,
    background = DeepBackground,
    onBackground = DeepOnBackground,
    surface = DeepSurface,
    onSurface = DeepOnBackground,
    surfaceVariant = DeepSurfaceVariant,
    onSurfaceVariant = DeepOnSurfaceVariant,
    outline = DeepOutline,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = OceanPrimary,
    onPrimary = OceanOnPrimary,
    primaryContainer = OceanPrimaryContainer,
    onPrimaryContainer = OceanOnPrimaryContainer,
    secondary = AquaSecondary,
    onSecondary = AquaOnSecondary,
    secondaryContainer = AquaSecondaryContainer,
    onSecondaryContainer = AquaOnSecondaryContainer,
    tertiary = TealTertiary,
    onTertiary = TealOnTertiary,
    tertiaryContainer = TealTertiaryContainer,
    onTertiaryContainer = TealOnTertiaryContainer,
    background = MistBackground,
    onBackground = MistOnBackground,
    surface = MistSurface,
    onSurface = MistOnBackground,
    surfaceVariant = MistSurfaceVariant,
    onSurfaceVariant = MistOnSurfaceVariant,
    outline = MistOutline,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun WaterReminderTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
