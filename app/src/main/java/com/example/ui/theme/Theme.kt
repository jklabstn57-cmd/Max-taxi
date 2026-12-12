package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MaxTrackColorScheme = darkColorScheme(
    primary = MaxGold,
    onPrimary = MidnightNavy,
    primaryContainer = DeepRoyalBlue,
    onPrimaryContainer = MaxGoldLight,
    secondary = ElectricCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = GlassSurfaceElevated,
    onSecondaryContainer = TextPureWhite,
    tertiary = ElectricBlue,
    onTertiary = TextPureWhite,
    background = MidnightNavy,
    onBackground = TextOffWhite,
    surface = GlassSurface,
    onSurface = TextOffWhite,
    surfaceVariant = GlassSurfaceElevated,
    onSurfaceVariant = TextSilverBlue,
    outline = ElectricBlueBorder,
    outlineVariant = MaxGoldBorder,
    error = StatusRed,
    onError = TextPureWhite
)

private val MaxTrackShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MaxTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaxTrackColorScheme,
        typography = Typography,
        shapes = MaxTrackShapes,
        content = content
    )
}
