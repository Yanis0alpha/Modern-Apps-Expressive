package com.vayunmathur.youpipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.youpipe.platform.PlaybackHandoff
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Space between the folded page and the window's left edge, as the corner player has. */
private val CornerMargin = Spacing.lg

/**
 * How far above the window's bottom edge the folded page comes to rest: the floating bar's band,
 * so the corner lands where the small player sits rather than under the bar that is about to
 * reappear.
 */
private val CornerClearance = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.lg

/**
 * The video screen carried in and out as one movement, the way YouTube does it: the picture
 * shrinks into the bottom-left corner, and the information below it - the title, the actions, the
 * comments - slides down out of the window at its own size, carrying its own ground with it.
 *
 * The page is not scaled as a whole. Scaling it took the information down with the picture, so the
 * two never came apart; here each layer is given its own movement: [content] receives one modifier
 * for the player and one for the information, and applies each to its own node. What the two
 * layers share is [reveal] - 0 is the corner, 1 is the window - so dragging moves both, and the
 * navigation bar rises with the same value instead of appearing once the animation has finished.
 *
 * The page also owns its ground: an opaque layer that fades as the page folds, because the screen
 * the video was opened from is still composed underneath it.
 *
 * The drag is handed back as a modifier instead of being applied here because only the video
 * itself should fold the page - the description and the comments below it still scroll.
 */
@Composable
internal fun MinimizableVideoPage(
    fullscreen: Boolean,
    onExitFullscreen: () -> Unit,
    onMinimized: () -> Unit,
    content: @Composable (playerModifier: Modifier, infoModifier: Modifier) -> Unit,
) {
    val reveal = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var minimizing by remember { mutableStateOf(false) }
    val dragJob = remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        reveal.animateTo(1f)
    }
    LaunchedEffect(minimizing) {
        if (!minimizing) return@LaunchedEffect
        // Before the page lets go of its own controller, the corner must already be holding one:
        // a session with no controller at all is a session that finishes.
        PlaybackHandoff.wantCorner()
        reveal.animateTo(0f)
        onMinimized()
    }
    // The bar is not in this composition, so the movement is published for it to read.
    LaunchedEffect(reveal) {
        snapshotFlow { reveal.value }.collect { VideoPageReveal.progress = it }
    }
    DisposableEffect(Unit) {
        onDispose { VideoPageReveal.progress = 1f }
    }

    // Back folds the page the same way the swipe does; in fullscreen it only leaves fullscreen.
    BackHandler {
        if (fullscreen) onExitFullscreen() else minimizing = true
    }

    val dragModifier = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = {
                if (reveal.value < 0.72f) {
                    minimizing = true
                } else {
                    scope.launch { reveal.animateTo(1f) }
                }
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                val target = (reveal.value - dragAmount / size.height * 1.8f).coerceIn(0f, 1f)
                // One snap at a time. A coroutine per touch event queues behind the one before it
                // and the picture ends up following the finger a few frames late, which is what a
                // drag that feels heavy is.
                dragJob.value?.cancel()
                dragJob.value = scope.launch { reveal.snapTo(target) }
            },
        )
    }

    val ground = MaterialTheme.colorScheme.background

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageWidth = constraints.maxWidth.toFloat()
        val pageHeight = constraints.maxHeight.toFloat()

        // The picture: it shrinks and travels to the corner, rounded as it goes, and its own
        // height decides where the corner is so it lands exactly there.
        val playerModifier = dragModifier.then(
            Modifier.graphicsLayer {
                val progress = reveal.value
                val scale = 0.45f + 0.55f * progress
                scaleX = scale
                scaleY = scale
                val open = 1f - progress
                val playerHeight = size.height
                val cornerX = CornerMargin.toPx()
                val cornerY = pageHeight - CornerClearance.toPx() - scale * playerHeight
                translationX = open * (cornerX - (1f - scale) * pageWidth / 2f)
                translationY = open * (cornerY - (1f - scale) * playerHeight / 2f)
                if (progress < 1f) {
                    shape = RoundedCornerShape(((1f - progress) * 24).dp)
                    clip = true
                } else {
                    clip = false
                }
            }
        )

        // The information: full size, sliding straight down and off, with its own ground attached
        // so it leaves as one piece rather than dissolving over the screen it uncovers.
        val infoModifier = Modifier
            .graphicsLayer {
                translationY = (1f - reveal.value) * size.height
            }
            .background(ground)

        // The page's own ground, gone the moment the page starts to fold.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = reveal.value }
                .background(ground)
        )

        content(playerModifier, infoModifier)
    }
}
