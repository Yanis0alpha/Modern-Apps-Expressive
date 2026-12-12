package com.vayunmathur.youpipe.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Slider
import com.vayunmathur.library.ui.SliderDefaults
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.animatedDp
import com.vayunmathur.youpipe.network.SponsorSegment
import kotlin.math.PI
import kotlin.math.sin

/** The frame the bar sits in, and the bar itself: thin, with room for its wave. */
private val FrameCorner = 14.dp
private val BarHeight = 44.dp
private val BarThickness = 3.dp
private val BallRadius = 4.dp
private val WaveAmplitude = 4.dp
private val WaveLength = 36.dp
private val ClockCorner = 12.dp
private val ClockInner = 4.dp

/**
 * The playback bar: a thin wave that runs as the video plays and lies flat when it is paused,
 * with a bead at its head, inside a rounded frame, and the two clocks beside it.
 *
 * The wave is the state, not decoration: a running video gets a moving wave, a paused one settles
 * flat, so the bar answers "is this playing?" from across a room without reading the triangle.
 * The bead at the head is where the video is *now* - the part you look at when scrubbing - and
 * the yellow stretches are the SponsorBlock segments, still drawn in place.
 *
 * The frame is rounded because everything else in this app is: a bare line on the video would be
 * the one square thing left.
 *
 * Seeking rides on an invisible slider laid over the drawing, so dragging, tapping and the
 * accessibility slider semantics all still work while the visible bar is ours.
 */
@Composable
internal fun VideoProgressBar(
    currentPosition: Long,
    bufferedPosition: Long,
    duration: Long,
    isPlaying: Boolean,
    sponsorSegments: List<SponsorSegment>,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wave = rememberInfiniteTransition(label = "video-progress-wave")
    val phase by wave.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
        label = "video-progress-wave-phase",
    )
    // Paused: the wave settles to nothing and the bar is a flat line.
    val amplitude = animatedDp(if (isPlaying) WaveAmplitude else 0.dp)

    val indicatorColor = MaterialTheme.colorScheme.primary
    val bufferColor = Color.White.copy(alpha = 0.45f)
    val trackColor = Color.White.copy(alpha = 0.2f)
    val safeDuration = duration.coerceAtLeast(1L)
    val progress = (currentPosition.toFloat() / safeDuration).coerceIn(0f, 1f)
    val buffered = (bufferedPosition.toFloat() / safeDuration).coerceIn(0f, 1f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(FrameCorner),
        color = Color.Black.copy(alpha = 0.35f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .padding(horizontal = 12.dp),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val centerY = size.height / 2f
                val headX = size.width * progress
                val bufferedX = size.width * buffered
                val thickness = BarThickness.toPx()

                drawLine(
                    color = bufferColor,
                    start = Offset(0f, centerY),
                    end = Offset(bufferedX, centerY),
                    strokeWidth = thickness,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = trackColor,
                    start = Offset(bufferedX, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = thickness,
                    cap = StrokeCap.Round,
                )

                sponsorSegments.forEach { segment ->
                    val startX = (segment.start.toFloat() / safeDuration).coerceIn(0f, 1f) * size.width
                    val endX = (segment.end.toFloat() / safeDuration).coerceIn(0f, 1f) * size.width
                    drawLine(
                        color = Color.Yellow.copy(alpha = 0.85f),
                        start = Offset(startX, centerY),
                        end = Offset(endX, centerY),
                        strokeWidth = thickness * 2f,
                        cap = StrokeCap.Round,
                    )
                }

                if (headX > 0f) {
                    val wavelength = WaveLength.toPx()
                    val amp = amplitude.toPx()
                    val path = Path()
                    var x = 0f
                    while (x <= headX) {
                        val y = centerY - amp * sin((x / wavelength) * 2f * PI.toFloat() + phase)
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 3f
                    }
                    val headY = centerY - amp * sin((headX / wavelength) * 2f * PI.toFloat() + phase)
                    path.lineTo(headX, headY)
                    drawPath(
                        path = path,
                        color = indicatorColor,
                        style = Stroke(width = thickness, cap = StrokeCap.Round),
                    )
                    drawCircle(
                        color = indicatorColor,
                        radius = BallRadius.toPx(),
                        center = Offset(headX, headY),
                    )
                }
            }

            Slider(
                value = progress,
                onValueChange = { onSeekChange((it * safeDuration).toLong()) },
                onValueChangeFinished = onSeekFinished,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.Transparent,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * The two clocks, elapsed and total, as one connected pair of chips.
 *
 * They used to be loose labels at either end of the bar, which put one of them exactly where the
 * bar starts and the other where it ends - so both looked like they belonged to the bar rather
 * than to each other. Together on one side, they read as the readout they are.
 */
@Composable
internal fun PlaybackClock(elapsed: String, total: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        ClockChip(
            text = elapsed,
            shape = RoundedCornerShape(
                topStart = ClockCorner,
                bottomStart = ClockCorner,
                topEnd = ClockInner,
                bottomEnd = ClockInner,
            ),
        )
        ClockChip(
            text = total,
            shape = RoundedCornerShape(
                topStart = ClockInner,
                bottomStart = ClockInner,
                topEnd = ClockCorner,
                bottomEnd = ClockCorner,
            ),
        )
    }
}

@Composable
private fun ClockChip(text: String, shape: Shape) {
    Surface(shape = shape, color = Color.Black.copy(alpha = 0.35f)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
