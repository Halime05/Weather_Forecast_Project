package com.example.yzgvt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SoftShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = SoftPinkPrimary,
    onPrimary = SoftPinkOnPrimary,
    secondary = SoftPinkSecondary,
    onSecondary = SoftPinkOnPrimary,
    tertiary = SoftPinkTertiary,
    onTertiary = SoftPinkText,
    background = SoftPinkBg,
    onBackground = SoftPinkText,
    surface = SoftPinkCard,
    onSurface = SoftPinkText,
    surfaceVariant = SoftPinkSurfaceVariant,
    onSurfaceVariant = SoftPinkMuted,
    outline = SoftPinkOutline,
    error = SoftPinkError,
    onError = SoftPinkOnPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftPinkPrimaryDark,
    onPrimary = SoftPinkText,
    secondary = SoftPinkSecondary,
    onSecondary = SoftPinkText,
    tertiary = SoftPinkTertiary,
    onTertiary = SoftPinkText,
    background = Color(0xFF231920),
    onBackground = Color(0xFFFCE4EC),
    surface = Color(0xFF31242E),
    onSurface = Color(0xFFFCE4EC),
    surfaceVariant = Color(0xFF453340),
    onSurfaceVariant = Color(0xFFD1B2C4),
    outline = Color(0xFF6B4F60),
    error = SoftPinkError,
    onError = SoftPinkOnPrimary
)

@Composable
fun YZGVTTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = SoftShapes,
        content = content
    )
}
