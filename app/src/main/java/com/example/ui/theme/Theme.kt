package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = PureIvory,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDark,
    secondary = ChampagneGold,
    onSecondary = PureIvory,
    secondaryContainer = SoftGoldTint,
    onSecondaryContainer = DeepBronze,
    tertiary = MaroonAccent,
    onTertiary = PureIvory,
    background = CreamCanvas,
    onBackground = EspressoInk,
    surface = PureIvory,
    onSurface = EspressoInk,
    surfaceVariant = WarmLinen,
    onSurfaceVariant = MutedSepia,
    surfaceContainerLowest = PureIvory,
    surfaceContainerLow = CreamCanvas,
    surfaceContainer = WarmLinen,
    surfaceContainerHigh = SoftParchment,
    outline = SubtleOutline,
    outlineVariant = SoftParchment,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = GoldHighlight,
    onPrimary = ObsidianBg,
    primaryContainer = DeepBronze,
    onPrimaryContainer = SoftGoldTint,
    secondary = EmeraldSoft,
    onSecondary = EmeraldDark,
    secondaryContainer = EmeraldPrimary,
    onSecondaryContainer = EmeraldSoft,
    tertiary = GoldHighlight,
    background = ObsidianBg,
    onBackground = WarmIvoryText,
    surface = ObsidianSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedGoldGray,
    outline = DeepBronze,
    error = ErrorCrimson
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun UndanganKitaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
