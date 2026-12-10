package de.lovecounter.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFD81B60),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3E001D),
    secondary = Color(0xFF7E57C2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEADDFF),
    onSecondaryContainer = Color(0xFF21005D),
    background = Color(0xFFFFF4F7),
    onBackground = Color(0xFF2B1B20),
    surface = Color.White,
    onSurface = Color(0xFF2B1B20),
    surfaceVariant = Color(0xFFFCE4EC),
    onSurfaceVariant = Color(0xFF5E4048)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF8DB0),
    onPrimary = Color(0xFF5E0A2D),
    primaryContainer = Color(0xFF7E1F44),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFCFBCFF),
    onSecondary = Color(0xFF381E72),
    secondaryContainer = Color(0xFF4F378B),
    onSecondaryContainer = Color(0xFFEADDFF),
    background = Color(0xFF1C1014),
    onBackground = Color(0xFFF5DDE3),
    surface = Color(0xFF2A1A20),
    onSurface = Color(0xFFF5DDE3),
    surfaceVariant = Color(0xFF3A262D),
    onSurfaceVariant = Color(0xFFD7BFC6)
)

/** Rosa-lila Verlauf für Kopfbereiche. */
val LoveGradient = Brush.linearGradient(listOf(Color(0xFFEC407A), Color(0xFF9C5BD6)))

@Composable
fun LoveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
