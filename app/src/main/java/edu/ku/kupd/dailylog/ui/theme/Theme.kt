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

// Police Theme (night-shift dark mode) palette
val PoliceBlack = Color(0xFF000000)
val PoliceCharcoal = Color(0xFF0A0E14)
val PoliceCharcoalRaised = Color(0xFF111821)
val PoliceBlue = Color(0xFF00A8FF)
val PoliceBlueText = Color(0xFF29B6F6)
val PoliceIceBlue = Color(0xFF80D8FF)
val PoliceIceBlueLight = Color(0xFFB3E5FC)
val PoliceBorderBlue = Color(0xFF1E88E5)
val PoliceBorderBlueLowAlpha = Color(0x661E88E5) // #1E88E5 @ 40% alpha
val PoliceBlueContainer = Color(0xFF002A40)
val PoliceBlueTonal = Color(0xFF0D2B45)       // tonal buttons, selected chips, nav pill
val PoliceInverseAccent = Color(0xFF00456B)   // snackbar action on ice-blue snackbar
val PolicePopup = Color(0xFF121A24)           // menus, nav bar
val PolicePopupHigh = Color(0xFF161E2A)       // dialogs
val PolicePopupHighest = Color(0xFF1C2633)
// Red is reserved for `secondary` only: delete icon, active-mic tint, warning icon.
val PoliceRed = Color(0xFFFF5252)

/**
 * Light mode: the palette that was previously the app's dark mode.
 * Built with darkColorScheme() so every role not listed (outline, error,
 * surfaceContainer*, etc.) gets defaults that match these dark-toned values.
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

/** Dark mode: high-contrast "Police Theme" for night visibility on OLED screens. */
private val PoliceDarkColors = darkColorScheme(
    primary = PoliceBlue,
    onPrimary = PoliceBlack,
    primaryContainer = PoliceBlueContainer,
    onPrimaryContainer = PoliceIceBlue,
    inversePrimary = PoliceInverseAccent,
    secondary = PoliceRed,
    onSecondary = PoliceBlack,
    secondaryContainer = PoliceBlueTonal,
    onSecondaryContainer = PoliceIceBlue,
    tertiary = PoliceIceBlueLight,
    onTertiary = PoliceBlack,
    tertiaryContainer = PoliceBlueContainer,
    onTertiaryContainer = PoliceIceBlueLight,
    background = PoliceBlack,
    onBackground = PoliceBlueText,
    surface = PoliceCharcoal,
    onSurface = PoliceBlueText,
    surfaceVariant = PoliceCharcoalRaised,
    onSurfaceVariant = PoliceIceBlue,
    surfaceTint = PoliceBorderBlue,
    inverseSurface = PoliceIceBlue,
    inverseOnSurface = PoliceBlack,
    outline = PoliceBorderBlue,
    outlineVariant = PoliceBorderBlueLowAlpha,
    scrim = PoliceBlack,
    surfaceBright = PoliceCharcoalRaised,
    surfaceDim = PoliceBlack,
    surfaceContainerLowest = PoliceBlack,
    surfaceContainerLow = PoliceBlack,
    surfaceContainer = PolicePopup,
    surfaceContainerHigh = PolicePopupHigh,
    surfaceContainerHighest = PolicePopupHighest
)

/** Border drawn around cards: subtle blue outline in Police dark mode, none in light mode. */
val LocalCardBorder = staticCompositionLocalOf<BorderStroke?> { null }

/** Current theme's card border, for `Card(border = kupdCardBorder())`. */
@Composable
@ReadOnlyComposable
fun kupdCardBorder(): BorderStroke? = LocalCardBorder.current

@Composable
fun KupdTheme(
    darkModeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDark = darkModeOverride ?: isSystemInDarkTheme()
    val cardBorder = if (useDark) BorderStroke(1.dp, PoliceBorderBlueLowAlpha) else null
    CompositionLocalProvider(LocalCardBorder provides cardBorder) {
        MaterialTheme(
            colorScheme = if (useDark) PoliceDarkColors else LightColors,
            content = content
        )
    }
}
