package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val JarvisDarkColorScheme = darkColorScheme(
    primary = JarvisPrimary,
    onPrimary = JarvisBackground,
    primaryContainer = JarvisPrimaryContainer,
    onPrimaryContainer = JarvisOnPrimaryContainer,
    secondary = JarvisSecondary,
    onSecondary = JarvisBackground,
    background = JarvisBackground,
    onBackground = JarvisOnBackground,
    surface = JarvisSurface,
    onSurface = JarvisOnSurface,
    surfaceVariant = JarvisSurfaceVariant,
    onSurfaceVariant = JarvisOnSurface,
    error = JarvisError,
    onError = JarvisBackground
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisDarkColorScheme,
        typography = Typography,
        content = content
    )
}
