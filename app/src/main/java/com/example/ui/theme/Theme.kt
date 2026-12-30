package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SohaibDarkColorScheme =
  darkColorScheme(
    primary = ElectricPurple,
    onPrimary = TextPrimary,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = NeonVioletBright,
    secondary = CyberBlue,
    onSecondary = PureBlack,
    secondaryContainer = CyberBlueDeep,
    onSecondaryContainer = CyberBlue,
    tertiary = TrophyGold,
    onTertiary = PureBlack,
    tertiaryContainer = TrophyGoldContainer,
    onTertiaryContainer = TrophyGold,
    background = PureBlack,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = VoidObsidian,
    surfaceContainer = CosmicSurface,
    surfaceContainerHigh = ArenaCard,
    surfaceContainerHighest = ArenaCardElevated,
    outline = ArenaBorder,
    outlineVariant = ArenaBorder.copy(alpha = 0.55f),
    error = PlasmaCrimson,
    onError = TextPrimary,
    errorContainer = PlasmaCrimsonContainer,
    onErrorContainer = PlasmaCrimson,
  )

val SohaibShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun SohaibBattleTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = SohaibDarkColorScheme,
    typography = Typography,
    shapes = SohaibShapes,
    content = content,
  )
}
