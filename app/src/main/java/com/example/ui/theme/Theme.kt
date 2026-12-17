package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PakTokColorScheme = darkColorScheme(
    primary = PakCrimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4B1020),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = PakCyan,
    onSecondary = Color(0xFF002022),
    secondaryContainer = Color(0xFF0B3538),
    onSecondaryContainer = PakCyan,
    tertiary = PakGold,
    onTertiary = Color(0xFF1A1400),
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = ObsidianCard,
    outline = ObsidianBorder,
    error = Color(0xFFFF5A79),
    onError = Color.White,
)

private val PakTokShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun PakTokTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PakTokColorScheme,
        typography = Typography,
        shapes = PakTokShapes,
        content = content
    )
}
