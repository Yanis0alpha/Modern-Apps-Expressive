package com.vayunmathur.youpipe.ui

import android.os.Build
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.vayunmathur.library.ui.DynamicTheme

/**
 * Veyro's own palette, for devices that have no wallpaper colours to extract.
 *
 * Material You needs Android 12: below [Build.VERSION_CODES.S] the framework has no tonal
 * palette to derive, so `dynamicDarkColorScheme` hands back Material's stock scheme — a light
 * one — over a feed this app draws black. That is what made the bar white with dark icons on
 * the XCover 4s.
 *
 * So the app carries a palette of its own for those devices, built around the mark's deep
 * purple (#2A1658): black ground (the feed is black everywhere else), cards one step up in
 * purple, and the selected tab's pill on [ColorScheme][androidx.compose.material3.ColorScheme]'s
 * secondary container so it reads as the same control it is on Android 12+.
 *
 * Always dark, not light/dark: the design has no light variant — the feed, the player and the
 * sheets are black by construction — so following the system's light mode would only produce a
 * half-light app that nothing else was drawn for.
 */
internal val VeyroColorScheme = darkColorScheme(
    primary = Color(0xFFCBB8FF),
    onPrimary = Color(0xFF2A1658),
    primaryContainer = Color(0xFF3F2B73),
    onPrimaryContainer = Color(0xFFE9DDFF),
    inversePrimary = Color(0xFF66539E),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A3F6B),
    onSecondaryContainer = Color(0xFFE9DEF9),
    tertiary = Color(0xFFEFB8C8),
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD9E2),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE9E1F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFE9E1F5),
    surfaceVariant = Color(0xFF494054),
    onSurfaceVariant = Color(0xFFC9C0DA),
    surfaceTint = Color(0xFFCBB8FF),
    inverseSurface = Color(0xFFE9E1F5),
    inverseOnSurface = Color(0xFF1B1526),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF948CA6),
    outlineVariant = Color(0xFF494054),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A2F4E),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF14101C),
    surfaceContainer = Color(0xFF1B1526),
    surfaceContainerHigh = Color(0xFF241C33),
    surfaceContainerHighest = Color(0xFF2E2440),
)

/** Where the appearance switch lives: wallpaper colours on, Veyro's palette off. */
internal const val DynamicColorKey = "dynamic_color"

/**
 * The app's theme: wallpaper colours where the platform has them and the user wants them,
 * [VeyroColorScheme] otherwise.
 *
 * Both branches go through [MaterialExpressiveTheme] so shapes and the motion scheme are the
 * same either way — only the colours differ. Below Android 12 there is nothing to extract, so
 * [dynamicColor] cannot turn the first branch on and the palette is used whatever it says; the
 * settings page greys its switch out for exactly that reason.
 */
@Composable
internal fun VeyroTheme(dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DynamicTheme(content = content)
    } else {
        MaterialExpressiveTheme(
            colorScheme = VeyroColorScheme,
            typography = Typography(),
            content = content,
        )
    }
}
