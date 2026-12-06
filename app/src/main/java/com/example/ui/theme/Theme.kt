package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

@Immutable
data class InkoraColors(
  val isDark: Boolean,
  val background: Color,
  val card: Color,
  val primaryAccent: Color,
  val secondaryAccent: Color,
  val primaryText: Color,
  val mutedText: Color,
  val border: Color,
  val canvasGrid: Color,
  val subtleSurface: Color,
)

private val DarkInkoraColors =
  InkoraColors(
    isDark = true,
    background = DarkBackground,
    card = DarkCard,
    primaryAccent = DarkPrimaryAccent,
    secondaryAccent = DarkSecondaryAccent,
    primaryText = DarkPrimaryText,
    mutedText = DarkMutedText,
    border = DarkBorder,
    canvasGrid = Color(0xFF1A2233),
    subtleSurface = Color(0xFF111620),
  )

private val LightInkoraColors =
  InkoraColors(
    isDark = false,
    background = LightBackground,
    card = LightCard,
    primaryAccent = LightPrimaryAccent,
    secondaryAccent = LightSecondaryAccent,
    primaryText = LightPrimaryText,
    mutedText = LightMutedText,
    border = LightBorder,
    canvasGrid = Color(0xFFE2E8F0),
    subtleSurface = Color(0xFFF1F5F9),
  )

val LocalInkoraColors = staticCompositionLocalOf { DarkInkoraColors }

private val DarkMaterialColorScheme =
  darkColorScheme(
    primary = DarkPrimaryAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = DarkSecondaryAccent,
    secondary = DarkSecondaryAccent,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = DarkPrimaryText,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkCard,
    onSurface = DarkPrimaryText,
    surfaceVariant = Color(0xFF1A2232),
    onSurfaceVariant = DarkMutedText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = InkoraDanger,
    onError = Color.White,
  )

private val LightMaterialColorScheme =
  lightColorScheme(
    primary = LightPrimaryAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightSecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightCard,
    onSurface = LightPrimaryText,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = LightMutedText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = InkoraDanger,
    onError = Color.White,
  )

val InkoraShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
  )

object InkoraTheme {
  val colors: InkoraColors
    @Composable get() = LocalInkoraColors.current
}

@Composable
fun InkoraTheme(
  darkTheme: Boolean,
  fontSizePreset: FontSizePreset = FontSizePreset.MEDIUM,
  content: @Composable () -> Unit,
) {
  val inkoraColors = if (darkTheme) DarkInkoraColors else LightInkoraColors
  val colorScheme = if (darkTheme) DarkMaterialColorScheme else LightMaterialColorScheme

  CompositionLocalProvider(LocalInkoraColors provides inkoraColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = inkoraTypography(fontSizePreset.scale),
      shapes = InkoraShapes,
      content = content,
    )
  }
}
