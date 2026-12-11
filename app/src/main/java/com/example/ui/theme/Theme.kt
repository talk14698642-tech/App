package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ProStudioDarkColorScheme = darkColorScheme(
    primary = StudioPrimary,
    secondary = StudioSecondary,
    tertiary = StudioTertiary,
    background = StudioDarkBackground,
    surface = StudioSurface,
    surfaceVariant = StudioSurfaceVariant,
    onBackground = StudioOnBackground,
    onSurface = StudioOnSurface,
    outline = StudioOutline,
    error = StudioError
)

@Composable
fun ProStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProStudioDarkColorScheme,
        typography = Typography,
        content = content
    )
}

// Alias for compatibility if referenced as MyApplicationTheme
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    ProStudioTheme(content = content)
}
