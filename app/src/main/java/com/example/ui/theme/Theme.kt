package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GuyubLightColorScheme = lightColorScheme(
  primary = ForestGreen,
  onPrimary = Color.White,
  primaryContainer = SoftSageContainer,
  onPrimaryContainer = OnSoftSageContainer,
  secondary = SageLeaf,
  onSecondary = Color.White,
  secondaryContainer = WarmIvorySurface,
  onSecondaryContainer = InkCharcoal,
  tertiary = WarmAmberAccent,
  onTertiary = Color.White,
  tertiaryContainer = SoftAmberContainer,
  onTertiaryContainer = OnSoftAmberContainer,
  background = WarmCreamBackground,
  onBackground = InkCharcoal,
  surface = PureWarmCard,
  onSurface = InkCharcoal,
  surfaceVariant = WarmIvorySurface,
  onSurfaceVariant = MutedMossText,
  outline = WarmBorderOutline,
  outlineVariant = Color(0xFFE8E1D3),
  error = TerracottaAlert,
  onError = Color.White,
  errorContainer = SoftTerracottaContainer,
  onErrorContainer = OnSoftTerracottaContainer,
)

private val GuyubDarkColorScheme = darkColorScheme(
  primary = DarkMintPrimary,
  onPrimary = DarkOnMintPrimary,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = DarkOnPrimaryContainer,
  secondary = SageLeaf,
  onSecondary = Color.White,
  secondaryContainer = DarkForestSurfaceVariant,
  onSecondaryContainer = DarkWarmCreamText,
  tertiary = Color(0xFFFBBF24),
  onTertiary = Color(0xFF422006),
  tertiaryContainer = Color(0xFF5C3A0B),
  onTertiaryContainer = SoftAmberContainer,
  background = DarkForestBackground,
  onBackground = DarkWarmCreamText,
  surface = DarkForestSurface,
  onSurface = DarkWarmCreamText,
  surfaceVariant = DarkForestSurfaceVariant,
  onSurfaceVariant = DarkMutedText,
  outline = Color(0xFF3E4E44),
  outlineVariant = Color(0xFF2B3830),
  error = Color(0xFFFCA5A5),
  onError = Color(0xFF450A0A),
  errorContainer = Color(0xFF7F1D1D),
  onErrorContainer = SoftTerracottaContainer,
)

val GuyubShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GuyubRt10Theme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) GuyubDarkColorScheme else GuyubLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = GuyubTypography,
    shapes = GuyubShapes,
    content = content,
  )
}
