package edu.ku.kupd.dailylog.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val KuBlue = Color(0xFF0051BA)
val KuBlueDark = Color(0xFF00367D)
val KuBlueLight = Color(0xFF5C9DFF)
val KuCrimson = Color(0xFFD5001C)
val KuGold = Color(0xFFFFC82D)

private val LightColors = lightColorScheme(
    primary = KuBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FF),
    onPrimaryContainer = Color(0xFF001B3F),
    secondary = KuCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD9),
    onSecondaryContainer = Color(0xFF410004),
    tertiary = Color(0xFF7B5800),
    background = Color(0xFFF6F8FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EEF6),
    onSurface = Color(0xFF121822),
    onSurfaceVariant = Color(0xFF444E5E)
)

private val DarkColors = darkColorScheme(
    primary = KuBlueLight,
    onPrimary = Color(0xFF00285E),
    primaryContainer = Color(0xFF003D8E),
    onPrimaryContainer = Color(0xFFD8E6FF),
    secondary = Color(0xFFFF6B78),
    onSecondary = Color(0xFF5A000A),
    secondaryContainer = Color(0xFF7E0011),
    onSecondaryContainer = Color(0xFFFFDAD9),
    tertiary = KuGold,
    background = Color(0xFF0B1018),
    surface = Color(0xFF131B26),
    surfaceVariant = Color(0xFF1F2A3A),
    onSurface = Color(0xFFEAF0F8),
    onSurfaceVariant = Color(0xFFAAB6C8)
)

@Composable
fun KupdTheme(
    darkModeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDark = darkModeOverride ?: isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        content = content
    )
}
