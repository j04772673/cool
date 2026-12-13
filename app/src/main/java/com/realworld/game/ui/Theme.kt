package com.realworld.game.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF00201C),
    background = Color(0xFF0B1118),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF131C26),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1B2733),
    onSurfaceVariant = Color(0xFF9FB0C0),
    error = Color(0xFFFF6B6B)
)

@Composable
fun RealWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Dark, content = content)
}
