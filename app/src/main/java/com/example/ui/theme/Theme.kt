package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = StudioPrimary,
    onPrimary = Color.White,
    secondary = StudioSecondary,
    onSecondary = Color.Black,
    tertiary = StudioTertiary,
    onTertiary = Color.White,
    background = StudioBackground,
    onBackground = Color(0xFFE2E4F0),
    surface = StudioSurface,
    onSurface = Color(0xFFE2E4F0),
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = Color(0xFFB0B4CE),
    outline = StudioBorder
)

private val LightColorScheme = darkColorScheme(
    primary = StudioPrimary,
    onPrimary = Color.White,
    secondary = StudioSecondary,
    onSecondary = Color.Black,
    tertiary = StudioTertiary,
    onTertiary = Color.White,
    background = StudioBackground,
    onBackground = Color(0xFFE2E4F0),
    surface = StudioSurface,
    onSurface = Color(0xFFE2E4F0),
    surfaceVariant = StudioSurfaceVariant,
    onSurfaceVariant = Color(0xFFB0B4CE),
    outline = StudioBorder
)

@Composable
fun PodcastAutoEditorTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
