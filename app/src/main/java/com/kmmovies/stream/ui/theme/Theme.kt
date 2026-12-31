package com.kmmovies.stream.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF0A0A0A)
val Accent = Color(0xFFE50914)

private val Scheme = darkColorScheme(
    primary = Accent, onPrimary = Color.White,
    background = Ink, onBackground = Color.White,
    surface = Color(0xFF161616), onSurface = Color.White,
    surfaceVariant = Color(0xFF232323), onSurfaceVariant = Color(0xFFB3B3B3),
)

@Composable
fun KmTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Scheme, content = content)