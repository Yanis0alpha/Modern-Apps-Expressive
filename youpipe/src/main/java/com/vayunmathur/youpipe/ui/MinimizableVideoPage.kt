package com.vayunmathur.youpipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.youpipe.platform.PlaybackHandoff
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far above the window's bottom edge the folded page comes to rest: the floating bar's band,
 * so the corner lands where the small player sits rather than under the bar that is about to
 * reappear.
 */
private val CornerClearance = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.lg

/**
 * The video screen carried in and out as one movement: up out of the bottom edge as a rounded
 * rectangle that grows until it fills the window, and back down into the bottom-left corner.
 *
 * One value drives it, [reveal] - 0 is the corner, 1 is the window - and only the page's layer
 * reads it. The page is never re-measured and the bar under it never moves, which is the whole
 * reason this is a scaled layer rather than an animated size: a video screen that grows its own
 * layout takes the bar and the system insets with it.
 *
 * The page comes apart as it folds. The picture keeps the movement - it shrinks into the corner -
 * while everything that describes the video (its title, its actions, its comments) belongs to the
 * open screen, not to the corner, so it slides down out of the way as the picture leaves. Two
 * modifiers carry that: [content] receives one for the player and one for the information below
 * it, and applies each to its own layer.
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

    // Back folds the page the same way the swipe does; in fullscreen it only leaves fullscreen.
    BackHandler {
        if (fullscreen) onExitFullscreen() else minimizing = true
    }

    val playerModifier = Modifier.pointerInput(Unit) {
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

    // The information leaves the open screen as the picture leaves it: down, and out.
    val infoModifier = Modifier.graphicsLayer {
        val progress = reveal.value
        translationY = (1f - progress) * size.height * 0.55f
        alpha = progress.coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val progress = reveal.value
                val scale = 0.45f + 0.55f * progress
                scaleX = scale
                scaleY = scale
                // Down, and across to the left: at rest the scaled page sits in the corner the
                // small player will appear in, so the two read as the same object - and it stops
                // clear of the navigation bar, which comes back the moment the page is gone.
                translationX = -(1f - progress) * size.width * 0.275f
                translationY = (1f - progress) * (size.height * 0.275f - CornerClearance.toPx())
                // Corners belong to the movement, not to the page at rest: once it is open the
                // layer stops clipping, so the video surface inside it is composited the plain
                // way rather than through a clipped layer.
                if (progress < 1f) {
                    shape = RoundedCornerShape(((1f - progress) * 24).dp)
                    clip = true
                } else {
                    clip = false
                }
            },
    ) {
        content(playerModifier, infoModifier)
    }
}
