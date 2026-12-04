package com.conex.router

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ConexColors = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF00363D),
    secondary = Color(0xFF8B5CF6),
    onSecondary = Color.White,
    background = Color(0xFF0B0F1A),
    surface = Color(0xFF131A2B),
    onBackground = Color(0xFFE6EAF2),
    onSurface = Color(0xFFE6EAF2),
    error = Color(0xFFFF6B6B)
)

@Composable
fun ConexTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ConexColors, content = content)
}
