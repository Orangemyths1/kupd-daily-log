package edu.ku.kupd.dailylog.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val KuBlue = Color(0xFF0051BA)
val KuBlueDark = Color(0xFF00367D)
val KuBlueLight = Color(0xFF5C9DFF)
val KuCrimson = Color(0xFFD5001C)
val KuGold = Color(0xFFFFC82D)

// ---- Police Theme (night) colors ----
val PoliceBlack = Color(0xFF000000)
val PoliceCharcoal = Color(0xFF0A0E14)
val PoliceCharcoalRaised = Color(0xFF111824)
val PoliceBlue = Color(0xFF00A8FF)
val PoliceBlueAlt = Color(0xFF29B6F6)
val PoliceIceBlue = Color(0xFF80D8FF)
val PoliceIceBlueSoft = Color(0xFFB3E5FC)
val PoliceBorderBlue = Color(0xFF1E88E5)
val PoliceNavy = Color(0xFF00243D)
val PoliceNavyDeep = Color(0xFF001829)
val PoliceError = Color(0xFFFF5370)

/**
 * Light mode: this is the exact palette that previously shipped as Dark Mode.
 * It is intentionally built with [darkColorScheme] so every token that was not
 * explicitly overridden keeps the same Material default it had before.
 */
private val LightColors = darkColorScheme(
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

/**
 * Dark mode: high-contrast "Police Theme" for night visibility.
 * Pure OLED black background, near-black cards with a faint blue outline,
 * bright police-blue lettering/accents and soft ice-blue secondary text.
 */
private val PoliceDarkColors = darkColorScheme(
    primary = PoliceBlue,
    onPrimary = PoliceBlack,
    primaryContainer = PoliceNavy,
    onPrimaryContainer = PoliceIceBlue,
    inversePrimary = PoliceBorderBlue,
    secondary = PoliceBlueAlt,
    onSecondary = PoliceBlack,
    secondaryContainer = PoliceNavyDeep,
    onSecondaryContainer = PoliceIceBlueSoft,
    tertiary = PoliceIceBlue,
    onTertiary = PoliceBlack,
    tertiaryContainer = PoliceNavyDeep,
    onTertiaryContainer = PoliceIceBlue,
    background = PoliceBlack,
    onBackground = PoliceBlue,
    surface = PoliceBlack,
    onSurface = PoliceBlue,
    surfaceVariant = PoliceCharcoal,
    onSurfaceVariant = PoliceIceBlue,
    surfaceTint = PoliceBlack,
    inverseSurface = PoliceIceBlueSoft,
    inverseOnSurface = PoliceBlack,
    error = PoliceError,
    onError = PoliceBlack,
    errorContainer = Color(0xFF3D0010),
    onErrorContainer = Color(0xFFFFB3C1),
    outline = PoliceBorderBlue,
    outlineVariant = PoliceBorderBlue.copy(alpha = 0.35f),
    scrim = PoliceBlack,
    surfaceBright = PoliceCharcoalRaised,
    surfaceDim = PoliceBlack,
    surfaceContainerLowest = PoliceBlack,
    surfaceContainerLow = PoliceBlack,
    surfaceContainer = PoliceCharcoal,
    surfaceContainerHigh = PoliceCharcoal,
    surfaceContainerHighest = PoliceCharcoalRaised
)

/** True while the Police (night) dark theme is active. */
val LocalPoliceTheme = staticCompositionLocalOf { false }

/**
 * Border for cards. In Police mode cards get a subtle bright-blue outline so
 * they stay distinct against the pure black background; otherwise no border.
 */
@Composable
@ReadOnlyComposable
fun kupdCardBorder(): BorderStroke? =
    if (LocalPoliceTheme.current) BorderStroke(1.dp, PoliceBorderBlue.copy(alpha = 0.45f)) else null

@Composable
fun KupdTheme(
    darkModeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDark = darkModeOverride ?: isSystemInDarkTheme()
    CompositionLocalProvider(LocalPoliceTheme provides useDark) {
        MaterialTheme(
            colorScheme = if (useDark) PoliceDarkColors else LightColors,
            content = content
        )
    }
}
