package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.vayunmathur.library.ui.MaterialTheme

/**
 * The shapes an app's pages are laid on.
 *
 * A flat ground is one tone and, on a phone, most of the screen: every card and every tile floats
 * on nothing. These are the material's own shapes — a circle, a squircle, a leaf, an arch, a pill,
 * a gem — dropped around the edges of the window at the app's container tones, so the ground has
 * depth without ever competing with what is written on it. They sit off the edges on purpose: a
 * shape that is only half in the window is a horizon, a shape that is entirely in it is a sticker.
 *
 * Nothing here is random at runtime. The arrangement is the same on every page and every launch,
 * which is what makes it a ground rather than something the app is doing to you: a wallpaper that
 * reshuffles when you change tabs would be a thing to look at, and this is a thing to look past.
 */
@Composable
internal fun ShapesBackdrop() {
    val scheme = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = if (maxWidth < maxHeight) maxWidth else maxHeight
        BackdropMotifs.forEach { motif ->
            Box(
                Modifier
                    .offset(x = maxWidth * motif.x, y = maxHeight * motif.y)
                    .size(width = unit * motif.width, height = unit * motif.width * motif.height)
                    .graphicsLayer {
                        rotationZ = motif.rotation
                        alpha = motif.alpha
                    }
                    .clip(motif.shape)
                    .background(scheme.tone(motif.tone))
            )
        }
    }
}

/** Which of the scheme's container tones a shape wears. */
private enum class Tone { Container, ContainerHigh, Primary, Secondary }

private fun androidx.compose.material3.ColorScheme.tone(tone: Tone): Color = when (tone) {
    Tone.Container -> surfaceContainer
    Tone.ContainerHigh -> surfaceContainerHigh
    Tone.Primary -> primaryContainer
    Tone.Secondary -> secondaryContainer
}

/**
 * One shape: what it is, what it is coloured, and where it is put.
 *
 * [x] and [y] are the shape's own top-left corner as a fraction of the window — negative and
 * greater than one are both welcome, that is how a shape leaves the page. [width] is a fraction of
 * the window's short side; [height] is that width's multiple, so a pill and a squircle can be the
 * same size in the file and different shapes on the screen.
 */
private data class Motif(
    val shape: Shape,
    val tone: Tone,
    val width: Float,
    val height: Float,
    val x: Float,
    val y: Float,
    val rotation: Float,
    val alpha: Float,
)

private val BackdropMotifs: List<Motif> = listOf(
    // The big one, off the bottom right: the corner the thumb rests in gets the most to look at.
    Motif(
        shape = CircleShape,
        tone = Tone.ContainerHigh,
        width = 0.86f,
        height = 1f,
        x = 0.54f,
        y = 0.82f,
        rotation = 0f,
        alpha = 0.42f,
    ),
    // A leaf leaving the top left corner.
    Motif(
        // Rounded on two opposite corners only: the shape is a leaf, not a lozenge.
        shape = RoundedCornerShape(
            topStart = 220.dp,
            topEnd = 0.dp,
            bottomEnd = 220.dp,
            bottomStart = 0.dp,
        ),
        tone = Tone.Secondary,
        width = 0.46f,
        height = 0.74f,
        x = -0.17f,
        y = 0.01f,
        rotation = -20f,
        alpha = 0.18f,
    ),
    // An arch standing against the right edge, mid-page.
    Motif(
        // Rounded at the top, nearly square at the bottom: an arch, not a pill.
        shape = RoundedCornerShape(
            topStart = 220.dp,
            topEnd = 220.dp,
            bottomEnd = 8.dp,
            bottomStart = 8.dp,
        ),
        tone = Tone.Container,
        width = 0.52f,
        height = 0.62f,
        x = 0.79f,
        y = 0.31f,
        rotation = 8f,
        alpha = 0.36f,
    ),
    // A squircle rising out of the left edge below the fold line.
    Motif(
        shape = RoundedCornerShape(percent = 36),
        tone = Tone.Primary,
        width = 0.34f,
        height = 1f,
        x = -0.07f,
        y = 0.56f,
        rotation = 18f,
        alpha = 0.15f,
    ),
    // A pill across the top, most of it above the bar.
    Motif(
        shape = RoundedCornerShape(percent = 50),
        tone = Tone.ContainerHigh,
        width = 0.72f,
        height = 0.26f,
        x = 0.14f,
        y = -0.06f,
        rotation = -14f,
        alpha = 0.32f,
    ),
    // A gem, small, between the circle and the arch.
    Motif(
        shape = CutCornerShape(percent = 30),
        tone = Tone.Container,
        width = 0.24f,
        height = 1f,
        x = 0.6f,
        y = 0.44f,
        rotation = 32f,
        alpha = 0.28f,
    ),
)
