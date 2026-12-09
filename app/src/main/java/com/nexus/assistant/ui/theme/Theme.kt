package com.nexus.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NexusPurple = Color(0xFF8B42FF)
val NexusBlue = Color(0xFF167BFF)
val NexusBg = Color(0xFF090D20)
val NexusGlow = Color(0xFFA88BFF)
val NexusSurface = Color(0xFF151B3D)

private val NexusColors = darkColorScheme(
    primary = NexusPurple,
    secondary = NexusBlue,
    tertiary = NexusGlow,
    background = NexusBg,
    surface = NexusSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun NexusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NexusColors, content = content)
}
