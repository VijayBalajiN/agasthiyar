package com.agasthiyar.guard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// The prototype is a deliberately fixed dark design, not a light/dark pair —
// so this ignores system theme and dynamic color rather than branching on them.
private val AgasthiyarColorScheme = darkColorScheme(
    background = AthenaBg,
    surface = AthenaSurface,
    surfaceVariant = AthenaSurfaceVariant,
    outline = AthenaBorder,
    onBackground = AthenaText,
    onSurface = AthenaText,
    onSurfaceVariant = AthenaTextDim,
    primary = AthenaBrass,
    onPrimary = AthenaBg,
    error = AthenaRust,
    onError = AthenaText,
    tertiary = AthenaSage,
)

@Composable
fun AgasthiyarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AgasthiyarColorScheme,
        typography = Typography,
        content = content
    )
}
