package com.sajid.neuraluniverse.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF07111F)
private val Surface = Color(0xFF101D2D)
private val Blue = Color(0xFF39B8FF)
private val Cyan = Color(0xFF85E7F5)
private val SoftWhite = Color(0xFFEAF1F8)

@Composable
fun SajidTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Blue,
            secondary = Cyan,
            background = Navy,
            surface = Surface,
            onPrimary = Navy,
            onBackground = SoftWhite,
            onSurface = SoftWhite,
            surfaceVariant = Color(0xFF1A2A3D),
            onSurfaceVariant = Color(0xFFB8C6D6),
            error = Color(0xFFFF8077)
        ),
        content = content
    )
}
