package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class NeumorphicColors(
    val canvas: Color,
    val surfaceTop: Color,
    val surfaceBottom: Color,
    val insetFill: Color,
    val highlight: Color,
    val shadow: Color,
    val insetShadow: Color,
    val rimLight: Color,
    val rimDark: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val crimsonTop: Color,
    val crimsonBottom: Color,
    val crimsonSoft: Color,
    val orangeTop: Color,
    val orangeBottom: Color,
    val orangeSoft: Color,
    val mint: Color,
    val mintSoft: Color,
    val isDark: Boolean,
)

val LightNeumorphicColors = NeumorphicColors(
    canvas = NeuCanvas,
    surfaceTop = NeuSurfaceTop,
    surfaceBottom = NeuSurfaceBottom,
    insetFill = NeuInsetFill,
    highlight = NeuHighlight,
    shadow = NeuShadow,
    insetShadow = NeuInsetShadow,
    rimLight = Color.White.copy(alpha = 0.85f),
    rimDark = Color(0xFFD0DAE9).copy(alpha = 0.45f),
    ink = NeuInk,
    muted = NeuMuted,
    divider = NeuDivider,
    crimsonTop = NeuCrimson,
    crimsonBottom = NeuCrimsonDeep,
    crimsonSoft = NeuCrimsonSoft,
    orangeTop = NeuOrange,
    orangeBottom = NeuOrangeDeep,
    orangeSoft = NeuOrangeSoft,
    mint = NeuMint,
    mintSoft = NeuMintSoft,
    isDark = false,
)

val DarkNeumorphicColors = NeumorphicColors(
    canvas = NeuDarkCanvas,
    surfaceTop = NeuDarkSurfaceTop,
    surfaceBottom = NeuDarkSurfaceBottom,
    insetFill = NeuDarkInsetFill,
    highlight = NeuDarkHighlight,
    shadow = NeuDarkShadow,
    insetShadow = NeuDarkInsetShadow,
    rimLight = Color.White.copy(alpha = 0.08f),
    rimDark = Color.Black.copy(alpha = 0.42f),
    ink = NeuDarkInk,
    muted = NeuDarkMuted,
    divider = NeuDarkDivider,
    crimsonTop = NeuDarkCrimson,
    crimsonBottom = NeuDarkCrimsonDeep,
    crimsonSoft = NeuDarkCrimsonSoft,
    orangeTop = NeuDarkOrange,
    orangeBottom = NeuDarkOrangeDeep,
    orangeSoft = Color(0xFF3A2410),
    mint = NeuDarkMint,
    mintSoft = NeuDarkMintSoft,
    isDark = true,
)

val LocalNeumorphicColors = staticCompositionLocalOf { LightNeumorphicColors }

object NeuTheme {
    val colors: NeumorphicColors
        @Composable get() = LocalNeumorphicColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = NeuCrimson,
    onPrimary = Color.White,
    primaryContainer = NeuCrimsonSoft,
    onPrimaryContainer = NeuCrimsonDeep,
    secondary = NeuInk,
    onSecondary = Color.White,
    secondaryContainer = NeuInsetFill,
    onSecondaryContainer = NeuInk,
    tertiary = NeuOrangeDeep,
    onTertiary = Color.White,
    background = NeuCanvas,
    onBackground = NeuInk,
    surface = NeuSurfaceTop,
    onSurface = NeuInk,
    surfaceVariant = NeuInsetFill,
    onSurfaceVariant = NeuMuted,
    outline = NeuDivider,
    outlineVariant = NeuDivider.copy(alpha = 0.65f),
    error = NeuCrimsonDeep,
    onError = Color.White,
    errorContainer = NeuCrimsonSoft,
    onErrorContainer = NeuCrimsonDeep,
)

private val DarkColorScheme = darkColorScheme(
    primary = NeuDarkCrimson,
    onPrimary = Color.White,
    primaryContainer = NeuDarkCrimsonSoft,
    onPrimaryContainer = Color(0xFFFFD8D5),
    secondary = NeuDarkInk,
    onSecondary = NeuDarkCanvas,
    secondaryContainer = NeuDarkInsetFill,
    onSecondaryContainer = NeuDarkInk,
    tertiary = NeuDarkOrange,
    onTertiary = NeuDarkCanvas,
    background = NeuDarkCanvas,
    onBackground = NeuDarkInk,
    surface = NeuDarkSurfaceTop,
    onSurface = NeuDarkInk,
    surfaceVariant = NeuDarkInsetFill,
    onSurfaceVariant = NeuDarkMuted,
    outline = NeuDarkDivider,
    outlineVariant = NeuDarkDivider.copy(alpha = 0.6f),
    error = NeuDarkCrimson,
    onError = Color.White,
    errorContainer = NeuDarkCrimsonSoft,
    onErrorContainer = Color(0xFFFFD8D5),
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val neuColors = if (darkTheme) DarkNeumorphicColors else LightNeumorphicColors

    CompositionLocalProvider(LocalNeumorphicColors provides neuColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content,
        )
    }
}
