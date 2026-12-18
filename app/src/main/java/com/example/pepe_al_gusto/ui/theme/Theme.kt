package com.example.pepe_al_gusto.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// El ciruela guía las acciones y la salvia identifica los pedidos listos.
private val claro = lightColorScheme(
    primary = Color(0xFF5F3B74), onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE0F6), onPrimaryContainer = Color(0xFF442654),
    secondary = Color(0xFF8A3C63), onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E2EF), onSecondaryContainer = Color(0xFF642744),
    tertiary = Color(0xFF486044), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3EEDC), onTertiaryContainer = Color(0xFF2E462C),
    background = Color(0xFFFAF7FC), surface = Color(0xFFFFFCFF),
    surfaceVariant = Color(0xFFF0EAF3), onSurface = Color(0xFF282131),
    onBackground = Color(0xFF282131), onSurfaceVariant = Color(0xFF62586A),
    outline = Color(0xFF85788C), outlineVariant = Color(0xFFE5DCE9),
    surfaceContainer = Color(0xFFF4EDF8), surfaceContainerHigh = Color(0xFFEEE5F3)
)

private val oscuro = darkColorScheme(
    primary = Color(0xFFDEBBF1), onPrimary = Color(0xFF372044),
    primaryContainer = Color(0xFF50325F), onPrimaryContainer = Color(0xFFF2DEF9),
    secondary = Color(0xFFF6B3D1), secondaryContainer = Color(0xFF68334E),
    onSecondaryContainer = Color(0xFFFBE0ED), tertiary = Color(0xFFBBD5B2),
    tertiaryContainer = Color(0xFF374E34), onTertiaryContainer = Color(0xFFDFF1D8),
    background = Color(0xFF1B1620), surface = Color(0xFF231C29),
    onSurface = Color(0xFFF5EDF7), onBackground = Color(0xFFF5EDF7),
    surfaceVariant = Color(0xFF403446), onSurfaceVariant = Color(0xFFCEC0D3),
    outline = Color(0xFF9B8DA3), outlineVariant = Color(0xFF4A3E51),
    surfaceContainer = Color(0xFF2E2535), surfaceContainerHigh = Color(0xFF392D40)
)

@Composable
fun PepeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) oscuro else claro,
        typography = Typography, content = content)
}
