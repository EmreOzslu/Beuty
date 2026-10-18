package com.beuty.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = darkColorScheme(
    primary = Color(0xFF3FD6C8),
    onPrimary = Color(0xFF00201D),
    secondary = Color(0xFFE8B866),
    background = Color(0xFF0E1420),
    surface = Color(0xFF151C2B),
    surfaceVariant = Color(0xFF1E2738),
    onBackground = Color(0xFFE3E6EC),
    onSurface = Color(0xFFE3E6EC),
)

@Composable
fun BeutyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
