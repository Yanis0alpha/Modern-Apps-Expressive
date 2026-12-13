package com.vayunmathur.youpipe.ui

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.vayunmathur.library.ui.DynamicTheme

/** A colour of the violet scheme, moved to the palette in force. */
private fun c(value: Long, palette: VeyroPalette): Color = tinted(Color(value), palette)

/**
 * Veyro's own palette, in the dark: the scheme the app was designed around.
 *
 * Material You needs Android 12: below [Build.VERSION_CODES.S] the framework has no tonal palette
 * to derive, so `dynamicDarkColorScheme` hands back Material's stock scheme — a light one — over a
 * feed this app draws black. That is what made the bar white with dark icons on the XCover 4s.
 *
 * So the app carries a palette of its own, built around the mark's deep purple (#2A1658): black
 * ground (the feed is black everywhere else), cards one step up in purple, and the selected tab's
 * pill on [ColorScheme][androidx.compose.material3.ColorScheme]'s secondary container so it reads
 * as the same control it is on Android 12+.
 *
 * Every other palette in [VeyroPalette] is this scheme moved around the colour wheel; see
 * [tinted]. The errors are left out of that: an error is red whatever the palette is.
 */
private fun darkScheme(palette: VeyroPalette): ColorScheme = darkColorScheme(
    primary = c(0xFFCBB8FF, palette),
    onPrimary = c(0xFF2A1658, palette),
    primaryContainer = c(0xFF3F2B73, palette),
    onPrimaryContainer = c(0xFFE9DDFF, palette),
    inversePrimary = c(0xFF66539E, palette),
    secondary = c(0xFFCCC2DC, palette),
    onSecondary = c(0xFF332D41, palette),
    secondaryContainer = c(0xFF4A3F6B, palette),
    onSecondaryContainer = c(0xFFE9DEF9, palette),
    tertiary = c(0xFFEFB8C8, palette),
    onTertiary = c(0xFF492532, palette),
    tertiaryContainer = c(0xFF633B48, palette),
    onTertiaryContainer = c(0xFFFFD9E2, palette),
    background = c(0xFF000000, palette),
    onBackground = c(0xFFE9E1F5, palette),
    surface = c(0xFF000000, palette),
    onSurface = c(0xFFE9E1F5, palette),
    surfaceVariant = c(0xFF494054, palette),
    onSurfaceVariant = c(0xFFC9C0DA, palette),
    surfaceTint = c(0xFFCBB8FF, palette),
    inverseSurface = c(0xFFE9E1F5, palette),
    inverseOnSurface = c(0xFF1B1526, palette),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = c(0xFF948CA6, palette),
    outlineVariant = c(0xFF494054, palette),
    scrim = Color(0xFF000000),
    surfaceBright = c(0xFF3A2F4E, palette),
    surfaceDim = c(0xFF000000, palette),
    surfaceContainerLowest = c(0xFF000000, palette),
    surfaceContainerLow = c(0xFF14101C, palette),
    surfaceContainer = c(0xFF1B1526, palette),
    surfaceContainerHigh = c(0xFF241C33, palette),
    surfaceContainerHighest = c(0xFF2E2440, palette),
)

/**
 * The same palette in the light: the same hue and the same steps, read the other way up.
 *
 * The ground is a paper-white rather than pure #FFFFFF, and the cards step down from it by the
 * same amounts the dark scheme steps up, so a page reads at the same contrast in either mode. The
 * accents are the deep tones of the dark scheme's primaries — #CBB8FF's counterpart is #5F49A6 —
 * because a colour that carries white text has to be dark, not pastel.
 */
private fun lightScheme(palette: VeyroPalette): ColorScheme = lightColorScheme(
    primary = c(0xFF5F49A6, palette),
    onPrimary = c(0xFFFFFFFF, palette),
    primaryContainer = c(0xFFE9DDFF, palette),
    onPrimaryContainer = c(0xFF22005D, palette),
    inversePrimary = c(0xFFCBB8FF, palette),
    secondary = c(0xFF625B71, palette),
    onSecondary = c(0xFFFFFFFF, palette),
    secondaryContainer = c(0xFFE8DEF8, palette),
    onSecondaryContainer = c(0xFF1D192B, palette),
    tertiary = c(0xFF7D5260, palette),
    onTertiary = c(0xFFFFFFFF, palette),
    tertiaryContainer = c(0xFFFFD9E2, palette),
    onTertiaryContainer = c(0xFF31111D, palette),
    background = c(0xFFFDF8FF, palette),
    onBackground = c(0xFF1C1B20, palette),
    surface = c(0xFFFDF8FF, palette),
    onSurface = c(0xFF1C1B20, palette),
    surfaceVariant = c(0xFFE7E0EC, palette),
    onSurfaceVariant = c(0xFF49454E, palette),
    surfaceTint = c(0xFF5F49A6, palette),
    inverseSurface = c(0xFF313034, palette),
    inverseOnSurface = c(0xFFF4EFF4, palette),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = c(0xFF79747E, palette),
    outlineVariant = c(0xFFCAC4D0, palette),
    scrim = Color(0xFF000000),
    surfaceBright = c(0xFFFDF8FF, palette),
    surfaceDim = c(0xFFDCD8E3, palette),
    surfaceContainerLowest = c(0xFFFFFFFF, palette),
    surfaceContainerLow = c(0xFFF7F2FA, palette),
    surfaceContainer = c(0xFFF1ECF4, palette),
    surfaceContainerHigh = c(0xFFECE6EE, palette),
    surfaceContainerHighest = c(0xFFE6E1E9, palette),
)

/** One palette, one brightness: what the whole app is painted in. */
internal fun veyroScheme(palette: VeyroPalette, dark: Boolean): ColorScheme =
    if (dark) darkScheme(palette) else lightScheme(palette)

/** The brightness the app is drawing in, for the pages that need to pick a colour by hand. */
internal val LocalDarkTheme = staticCompositionLocalOf { true }

/**
 * The app's theme: wallpaper colours where the platform has them and the user wants them, one of
 * the [VeyroPalette] schemes otherwise, in the brightness the appearance page asked for.
 *
 * Both branches go through [MaterialExpressiveTheme] so shapes and the motion scheme are the same
 * either way — only the colours differ. Below Android 12 there is nothing to extract, so
 * [dynamicColor] cannot turn the first branch on and the palette is used whatever it says; the
 * settings page greys its switch out for exactly that reason.
 */
@Composable
internal fun VeyroTheme(
    dynamicColor: Boolean,
    dark: Boolean,
    palette: VeyroPalette,
    content: @Composable () -> Unit,
) {
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DynamicTheme(darkTheme = dark, content = content)
    } else {
        MaterialExpressiveTheme(
            colorScheme = remember(palette, dark) { veyroScheme(palette, dark) },
            typography = Typography(),
            content = content,
        )
    }
}
