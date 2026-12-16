package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BetweenUsColorScheme = darkColorScheme(
    primary = WarmRose,
    onPrimary = MidnightNavy,
    primaryContainer = DarkPlum,
    onPrimaryContainer = WarmWhite,
    secondary = SoftLavender,
    onSecondary = MidnightNavy,
    secondaryContainer = ElevatedPlumCard,
    onSecondaryContainer = WarmWhite,
    tertiary = ChampagneGold,
    onTertiary = MidnightNavy,
    tertiaryContainer = ColorTokens.GoldContainer,
    onTertiaryContainer = ChampagneGold,
    background = MidnightNavy,
    onBackground = WarmWhite,
    surface = DeepSpaceSurface,
    onSurface = WarmWhite,
    surfaceVariant = ElevatedPlumCard,
    onSurfaceVariant = MutedLavenderGrey,
    outline = GlassBorder,
    error = SoftCoral,
    onError = MidnightNavy
)

private object ColorTokens {
    val GoldContainer = androidx.compose.ui.graphics.Color(0xFF33291E)
}

val BetweenUsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BetweenUsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BetweenUsColorScheme,
        typography = BetweenUsTypography,
        shapes = BetweenUsShapes,
        content = content
    )
}
