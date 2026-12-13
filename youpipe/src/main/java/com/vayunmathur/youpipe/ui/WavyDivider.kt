package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import kotlin.math.min

/** How far one crest rises, how long one crest is, and how thick the line is. */
private val WaveHeight = 3.dp
private val WaveLength = 18.dp
private val WaveThickness = 3.dp

/** How much of the accent the rule wears: enough to be a line, not enough to be a label. */
private const val WaveAlpha = 0.6f

/**
 * The rule between two stacks of tiles, drawn as the wave a progress bar wears.
 *
 * A flat hairline is a wall; this is drawn the way the app draws progress - the same waves, at
 * full width because the separation is complete, and standing still because it is a rule rather
 * than a loading state. Two stacks of the feed's tiles either side of it read as two groups of the
 * same page, which is what they are.
 *
 * Its height includes the crests: the Canvas is [WaveHeight] either side of the middle plus the
 * thickness of the line, so nothing clips and nothing has to know the amplitude to space it.
 */
@Composable
fun WavyDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = WaveAlpha)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(WaveHeight * 2f + WaveThickness),
    ) {
        val amplitude = WaveHeight.toPx()
        val wavelength = WaveLength.toPx()
        val middle = size.height / 2f
        val path = Path()
        path.moveTo(0f, middle)
        var x = 0f
        var rising = true
        while (x < size.width) {
            val next = min(x + wavelength / 2f, size.width)
            path.quadraticBezierTo(
                (x + next) / 2f,
                if (rising) middle - amplitude else middle + amplitude,
                next,
                middle,
            )
            rising = !rising
            x = next
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = WaveThickness.toPx(), cap = StrokeCap.Round),
        )
    }
}
