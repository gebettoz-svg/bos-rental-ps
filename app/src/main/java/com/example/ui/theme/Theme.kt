package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BosRentalDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OnBright,
    primaryContainer = LoungeSurfaceHigh,
    onPrimaryContainer = NeonCyan,
    secondary = WarmAmber,
    onSecondary = OnBright,
    secondaryContainer = ColorTokens.AmberContainer,
    onSecondaryContainer = WarmAmber,
    tertiary = NeonEmerald,
    onTertiary = OnBright,
    tertiaryContainer = ColorTokens.EmeraldContainer,
    onTertiaryContainer = NeonEmerald,
    error = CoralAlert,
    onError = OnBright,
    errorContainer = ColorTokens.CoralContainer,
    onErrorContainer = CoralAlert,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = LoungeSurface,
    onSurface = TextPrimary,
    surfaceVariant = LoungeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = LoungeBorder,
    outlineVariant = ColorTokens.SubtleBorder
)

object ColorTokens {
    val AmberContainer = androidx.compose.ui.graphics.Color(0xFF3B2E12)
    val EmeraldContainer = androidx.compose.ui.graphics.Color(0xFF103329)
    val CoralContainer = androidx.compose.ui.graphics.Color(0xFF3B1826)
    val VioletContainer = androidx.compose.ui.graphics.Color(0xFF281F44)
    val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF263150)
}

private val BosRentalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BosRentalPsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BosRentalDarkScheme,
        typography = AppTypography,
        shapes = BosRentalShapes,
        content = content
    )
}
