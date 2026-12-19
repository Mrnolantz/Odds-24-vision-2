package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Odds24DarkColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = PitchEmeraldContainer,
    onPrimaryContainer = PitchEmeraldBright,
    secondary = ElectricCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = ElectricCyan,
    tertiary = AmberGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberGold,
    error = LivePulseCoral,
    onError = TextPrimary,
    errorContainer = LiveCoralContainer,
    onErrorContainer = LivePulseCoral,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedBubble,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = BubbleSurfaceHigh,
    outline = BubbleBorder,
    outlineVariant = BubbleBorder
)

val Odds24Shapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun Odds24Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Odds24DarkColorScheme,
        typography = Odds24Typography,
        shapes = Odds24Shapes,
        content = content
    )
}
