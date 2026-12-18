package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalKhatmDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = EmeraldSoftText,
    secondary = BrushedGold,
    onSecondary = Color.White,
    secondaryContainer = GoldSoftContainer,
    onSecondaryContainer = GoldDeepText,
    tertiary = DeepEmeraldDark,
    onTertiary = Color.White,
    background = WarmOffWhite,
    onBackground = DarkSlate,
    surface = WarmIvoryCard,
    onSurface = DarkSlate,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedSlate,
    outline = SubtleSandBorder,
    outlineVariant = SubtleSandBorder,
    error = SoftErrorRed,
    onError = Color.White,
    errorContainer = SoftErrorContainer,
    onErrorContainer = SoftErrorRed
)

private val DarkColorScheme = darkColorScheme(
    primary = NightSoftEmerald,
    onPrimary = Color(0xFF062E1F),
    primaryContainer = NightEmeraldContainer,
    onPrimaryContainer = NightEmeraldText,
    secondary = NightSoftGold,
    onSecondary = Color(0xFF2D2103),
    secondaryContainer = NightGoldContainer,
    onSecondaryContainer = NightGoldText,
    tertiary = NightSoftEmerald,
    onTertiary = Color(0xFF062E1F),
    background = NightSlateBackground,
    onBackground = NightTextPrimary,
    surface = NightSlateCard,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSlateElevated,
    onSurfaceVariant = NightTextSecondary,
    outline = NightSlateBorder,
    outlineVariant = NightSlateBorder,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA)
)

val KhatmFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KhatmFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalKhatmDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KhatmFlowTypography,
            shapes = KhatmFlowShapes,
            content = content
        )
    }
}
