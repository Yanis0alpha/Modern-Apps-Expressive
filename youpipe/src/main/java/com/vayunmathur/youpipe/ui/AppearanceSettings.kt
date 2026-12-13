package com.vayunmathur.youpipe.ui

import androidx.annotation.StringRes
import com.vayunmathur.youpipe.R

/** Where the appearance switch lives: wallpaper colours on, the palette off. */
internal const val DynamicColorKey = "dynamic_color"

/** Which of [VeyroPalette] the app wears when wallpaper colours are off. */
internal const val PaletteKey = "palette"

/** Dark, light, or whatever the system is doing: see [ThemeMode]. */
internal const val ThemeModeKey = "theme_mode"

/** How a page answers a pull-to-refresh: see [com.vayunmathur.library.ui.RefreshMode]. */
internal const val RefreshModeKey = "refresh_mode"

/**
 * Dark, light, or the system's own choice.
 *
 * Auto is the switch that costs nothing: it follows [androidx.compose.foundation.isSystemInDarkTheme],
 * which the phone already recomputes at sunset. The two fixed choices exist because a video app is
 * often watched in the dark while the phone is in its daytime light mode.
 *
 * [Default] is dark rather than auto: the app was black before this was a choice, so following the
 * system silently would repaint it for everyone whose phone is in light mode.
 */
enum class ThemeMode(@StringRes val labelRes: Int) {
    Auto(R.string.theme_auto),
    Dark(R.string.theme_dark),
    Light(R.string.theme_light),
    ;

    companion object {
        val Default = Dark

        fun from(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: Default
    }
}

/**
 * The colours the app can wear when it is not following the wallpaper.
 *
 * [hueShift] and [saturation] turn one scheme into another: every palette is the violet scheme
 * turned around the colour wheel, so the container steps, the outlines and the ground stay in the
 * relation the design was built on. A grey has no hue to move, so for the two neutrals saturation
 * is the whole job — [Noir] takes every trace of colour out, a strict monochrome of greys on
 * black, and [Blanc] keeps a quarter of it at a warm hue, which is what makes it read as paper
 * rather than as a second grey.
 */
enum class VeyroPalette(
    val id: String,
    @StringRes val labelRes: Int,
    val hueShift: Float,
    val saturation: Float,
) {
    Blue("blue", R.string.palette_blue, -46f, 1f),
    Violet("violet", R.string.palette_violet, 0f, 1f),
    Red("red", R.string.palette_red, 95f, 1.05f),
    Noir("noir", R.string.palette_noir, 0f, 0f),
    Blanc("blanc", R.string.palette_blanc, 138.5f, 0.25f),
    ;

    companion object {
        val Default = Violet

        fun from(value: String?): VeyroPalette = entries.firstOrNull { it.id == value } ?: Default
    }
}
