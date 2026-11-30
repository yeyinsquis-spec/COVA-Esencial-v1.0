package com.cova.esencial.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// COVA 2.0 — Diseño neón profesional: fondo azul noche profundo,
// verde neón como color principal y cian neón como acento.
val CovaBgDark = Color(0xFF04070C)
val CovaSurfaceDark = Color(0xFF0A1210)
val CovaSurfaceElevated = Color(0xFF101F19)
val CovaGreenPrimary = Color(0xFF00FF9D)
val CovaGreenDark = Color(0xFF0B3D2A)
val CovaNeonCyan = Color(0xFF00E5FF)
val CovaNeonBorder = Color(0xFF1E5C46)
val CovaTextPrimary = Color(0xFFF2FFF9)
val CovaTextSecondary = Color(0xFF8FB8A8)
val CovaBorder = Color(0xFF1E5C46)
val CovaDanger = Color(0xFFFF4D5E)

private val CovaDarkColors = darkColorScheme(
    primary = CovaGreenPrimary,
    onPrimary = Color(0xFF02120A),
    primaryContainer = CovaGreenDark,
    onPrimaryContainer = CovaTextPrimary,
    secondary = CovaNeonCyan,
    onSecondary = Color(0xFF02141A),
    background = CovaBgDark,
    onBackground = CovaTextPrimary,
    surface = CovaSurfaceDark,
    onSurface = CovaTextPrimary,
    surfaceVariant = CovaSurfaceElevated,
    onSurfaceVariant = CovaTextSecondary,
    outline = CovaBorder,
    error = CovaDanger
)

@Composable
fun CovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CovaDarkColors,
        content = content
    )
}
