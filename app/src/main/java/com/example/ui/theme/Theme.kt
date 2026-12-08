package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val EclipseDarkColorScheme = darkColorScheme(
    primary = EclipseCyan,
    onPrimary = EclipseObsidian,
    primaryContainer = EclipseSurface,
    onPrimaryContainer = EclipseSilver,
    secondary = EclipseIndigo,
    onSecondary = EclipseObsidian,
    tertiary = EclipseGold,
    onTertiary = EclipseObsidian,
    background = EclipseObsidian,
    onBackground = EclipseSilver,
    surface = EclipseSlate,
    onSurface = EclipseSilver,
    surfaceVariant = EclipseSurface,
    onSurfaceVariant = EclipseMist,
    error = EclipseCrimson,
    onError = EclipseObsidian,
    outline = EclipseBorder
)

@Composable
fun EclipseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EclipseDarkColorScheme,
        typography = EclipseTypography,
        content = content
    )
}
