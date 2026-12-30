package com.crate.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CrateDarkColorScheme = darkColorScheme(
    primary = SpotifyGreen,
    onPrimary = CrateBlack,
    primaryContainer = SpotifyGreenDark,
    onPrimaryContainer = CrateTextPrimary,
    secondary = SpotifyGreen,
    onSecondary = CrateBlack,
    background = CrateBackground,
    onBackground = CrateTextPrimary,
    surface = CrateSurface,
    onSurface = CrateTextPrimary,
    surfaceVariant = CrateSurfaceVariant,
    onSurfaceVariant = CrateTextSecondary,
    error = CrateError,
    onError = CrateBlack
)

@Composable
fun CrateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrateDarkColorScheme,
        content = content
    )
}
