package com.spyalekos.spyhid.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SpyColors {
    val Background = Color(0xFF0F172A)
    val Surface = Color(0xFF1E293B)
    val SurfaceVariant = Color(0xFF334155)
    val Primary = Color(0xFF38BDF8)
    val Connected = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val DarkColors = darkColorScheme(
    primary = SpyColors.Primary,
    onPrimary = SpyColors.Background,
    background = SpyColors.Background,
    onBackground = SpyColors.TextPrimary,
    surface = SpyColors.Surface,
    onSurface = SpyColors.TextPrimary,
    surfaceVariant = SpyColors.SurfaceVariant,
    onSurfaceVariant = SpyColors.TextSecondary,
    error = SpyColors.Error
)

@Composable
fun SpyHidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
