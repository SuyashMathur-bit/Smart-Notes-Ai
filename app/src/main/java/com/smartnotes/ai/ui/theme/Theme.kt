package com.smartnotes.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OneUiLightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEEF4FF),
    onPrimaryContainer = Color(0xFF0E4998),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF111318),
    surface = Color.White,
    onSurface = Color(0xFF111318),
    surfaceVariant = Color(0xFFF2F2F5),
    onSurfaceVariant = Color(0xFF5C6270),
    outline = Color(0xFFE4E6EC),
    error = Color(0xFFDC2626)
)

private val OneUiDarkColors = darkColorScheme(
    primary = Color(0xFF66A9FF),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF132038),
    onPrimaryContainer = Color(0xFF93C5FD),
    background = Color(0xFF0D0E12),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF17191F),
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = Color(0xFF232732),
    onSurfaceVariant = Color(0xFF9BA1AE),
    outline = Color(0xFF262A34),
    error = Color(0xFFF87171)
)

@Composable
fun SmartNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) OneUiDarkColors else OneUiLightColors,
        content = content
    )
}
