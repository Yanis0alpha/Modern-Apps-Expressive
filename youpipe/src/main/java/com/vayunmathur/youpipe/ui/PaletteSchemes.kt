package com.vayunmathur.youpipe.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

/**
 * Moves a colour to the hue and the amount of colour a [VeyroPalette] asks for, in HSL.
 *
 * HSL rather than a tonal palette because the tones are already right: rotating a finished scheme
 * keeps every stepping stone — the container steps, the black ground, the outlines — where the
 * design put it. A grey has no hue to move, so scaling it is the whole job, which is what makes
 * the two neutral palettes read as cool and warm paper rather than as two identical greys.
 */
internal fun tinted(color: Color, palette: VeyroPalette): Color {
    if (palette.hueShift == 0f && palette.saturation == 1f) return color
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    if (hsl[1] == 0f) return color
    hsl[0] = (hsl[0] + palette.hueShift + 360f) % 360f
    hsl[1] = (hsl[1] * palette.saturation).coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

/** The four colours a palette's row shows: its accents and the tone its cards wear. */
internal fun paletteSwatches(palette: VeyroPalette, dark: Boolean): List<Color> {
    val scheme = veyroScheme(palette, dark)
    return listOf(
        scheme.primary,
        scheme.tertiary,
        scheme.primaryContainer,
        scheme.surfaceContainerHighest,
    )
}
