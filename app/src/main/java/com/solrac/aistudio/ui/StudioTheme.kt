package com.solrac.aistudio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioColors = darkColorScheme(
    primary = Color(0xFF80CBC4),
    secondary = Color(0xFF90CAF9),
    tertiary = Color(0xFFFFCC80),
    background = Color(0xFF101418),
    surface = Color(0xFF171E24),
    surfaceVariant = Color(0xFF263238)
)

@Composable
fun StudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = StudioColors, content = content)
}
