package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme =
  darkColorScheme(
    primary = AmberGold,
    onPrimary = AmberGoldDark,
    primaryContainer = AmberGoldSoft,
    onPrimaryContainer = AmberGold,
    secondary = KhakiOlive,
    onSecondary = KhakiOliveDark,
    secondaryContainer = TacticalSurfaceHigh,
    onSecondaryContainer = ParchmentWhite,
    tertiary = RecCrimson,
    onTertiary = ParchmentWhite,
    tertiaryContainer = RecCrimsonDark,
    onTertiaryContainer = ParchmentWhite,
    background = TacticalNight,
    onBackground = ParchmentWhite,
    surface = TacticalSurface,
    onSurface = ParchmentWhite,
    surfaceVariant = TacticalSurfaceVariant,
    onSurfaceVariant = KhakiMuted,
    outline = OutlineOlive,
    error = RecCrimson,
    onError = ParchmentWhite,
  )

private val TacticalShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PolzkomTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = TacticalDarkColorScheme,
    typography = AppTypography,
    shapes = TacticalShapes,
    content = content,
  )
}
