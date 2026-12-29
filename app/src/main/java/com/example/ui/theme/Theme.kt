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

private val LightColorScheme = lightColorScheme(
    primary = StudioCrimson,
    onPrimary = Color.White,
    primaryContainer = StudioCrimsonSoft,
    onPrimaryContainer = StudioCrimson,
    secondary = StudioInk,
    onSecondary = Color.White,
    secondaryContainer = StudioChromeLight,
    onSecondaryContainer = StudioInk,
    tertiary = StudioBrass,
    onTertiary = Color.White,
    background = StudioPaper,
    onBackground = StudioInk,
    surface = StudioPaperCard,
    onSurface = StudioInk,
    surfaceVariant = StudioChromeLight,
    onSurfaceVariant = StudioSlate,
    outline = StudioOutline,
    outlineVariant = Color(0xFFE7E4DC),
)

private val DarkColorScheme = darkColorScheme(
    primary = NoirCrimson,
    onPrimary = Color.White,
    primaryContainer = NoirCrimsonContainer,
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = NoirOnSurface,
    onSecondary = NoirBackground,
    secondaryContainer = NoirSurfaceVariant,
    onSecondaryContainer = NoirOnSurface,
    tertiary = StudioBrass,
    onTertiary = NoirBackground,
    background = NoirBackground,
    onBackground = NoirOnSurface,
    surface = NoirSurface,
    onSurface = NoirOnSurface,
    surfaceVariant = NoirSurfaceVariant,
    onSurfaceVariant = NoirOnSurfaceMuted,
    outline = NoirOutline,
    outlineVariant = Color(0xFF2B2F36),
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = StudioShapes,
        content = content,
    )
}
