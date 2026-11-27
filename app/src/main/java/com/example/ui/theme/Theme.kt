package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF04101C),
    primaryContainer = Color(0xFF0E2A3D),
    onPrimaryContainer = Color(0xFF7BEFFF),
    secondary = Color(0xFF0E1628),
    onSecondary = Color(0xFFF1F5F9),
    tertiary = Color(0xFF00E676),
    onTertiary = Color(0xFF041A0F),
    background = Color(0xFF060A14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0E1628),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF15213A),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1F304D),
    error = Color(0xFFFF3B5C),
    onError = Color(0xFFFFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0077B6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8F1FF),
    onPrimaryContainer = Color(0xFF003452),
    secondary = Color(0xFFEAF2FA),
    onSecondary = Color(0xFF0F172A),
    tertiary = Color(0xFF008F52),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAF2FA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD2DFEE),
    error = Color(0xFFD91E36),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isAppDarkMode,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
