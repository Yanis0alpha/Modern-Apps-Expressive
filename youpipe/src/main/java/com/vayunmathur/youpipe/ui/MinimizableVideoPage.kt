package com.vayunmathur.youpipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.LocalBottomBarClearance
import com.vayunmathur.library.ui.LocalPageBackdrop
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
 * The least travel a fold may be geared by, as a share of the window.
 *
 * The gear is normally the distance the picture itself covers on its way to the corner - see
 * [travelPx] below - so the page is under the finger instead of ahead of it. On a window shorter
 * than that distance this keeps a fold from becoming a switch.
 */
private const val FoldTravelFloor = 0.35f

/** Below this much page showing, letting go folds it rather than putting it back. */
private const val FoldThreshold = 0.7f

/** How fast, in pixels a second, a flick has to be to decide the fold on its own. */
private const val FlingVelocity = 1_100f

/** Putting the page back: quick, and with just enough give to read as a page, not a switch. */
private val Restoring = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)

/** Folding away into the corner: a little longer, because it has further to go. */
private val Folding = spring<Float>(dampingRatio = 0.9f, stiffness = Spring.StiffnessLow)

/** Opening from a corner tap: the same movement in reverse, at the same weight. */
private val Opening = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)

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
 * The fold keeps the finger's own distance: dragging half a window closes the page, and every
 * pixel dragged is a pixel of page, because a fold that answers a gesture late never feels like it
 * is being held. Letting go decides on the flick first and the distance second, so throwing the
 * page down or back up works from anywhere in the travel rather than only from the two ends.
 *
 * The page also owns its ground: an opaque layer that stays opaque until the page is most of the
 * way folded and only then lets the screen underneath show through, so the information is never
 * seen sliding over a page that has already gone.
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
    var reveal by remember { mutableFloatStateOf(0f) }
    // How far a finger has to travel to fold the page all the way, in pixels. Written from the
    // window's measurements below and read from the gesture, because a gesture block is not
    // recomposed and would otherwise keep the first window's size forever.
    val foldTravel = remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var minimizing by remember { mutableStateOf(false) }
    var restoreJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        animate(initialValue = reveal, targetValue = 1f, animationSpec = Opening) { value, _ ->
            reveal = value.coerceIn(0f, 1f)
        }
        // The window it grew out of has been left behind; nothing else needs where it was.
        VideoPageReveal.openLiftX = 0f
        VideoPageReveal.openLiftY = 0f
    }
    LaunchedEffect(minimizing) {
        if (!minimizing) return@LaunchedEffect
        // Before the page lets go of its own controller, the corner must already be holding one:
        // a session with no controller at all is a session that finishes.
        PlaybackHandoff.wantCorner()
        restoreJob?.cancel()
        animate(initialValue = reveal, targetValue = 0f, animationSpec = Folding) { value, _ ->
            reveal = value.coerceIn(0f, 1f)
        }
        onMinimized()
    }
    // The bar is not in this composition, so the movement is published for it to read.
    LaunchedEffect(Unit) {
        snapshotFlow { reveal }.collect { VideoPageReveal.progress = it }
    }
    DisposableEffect(Unit) {
        onDispose {
            VideoPageReveal.progress = 1f
            // Nothing is being opened from a window any more; a stale offset would tilt the next
            // fold by however far that window happened to be.
            VideoPageReveal.openLiftX = 0f
            VideoPageReveal.openLiftY = 0f
        }
    }

    // Back folds the page the same way the swipe does; in fullscreen it only leaves fullscreen.
    BackHandler {
        if (fullscreen) onExitFullscreen() else minimizing = true
    }

    /** Puts the page back where it was, whatever took it away from there. */
    fun restore() {
        restoreJob?.cancel()
        restoreJob = scope.launch {
            animate(initialValue = reveal, targetValue = 1f, animationSpec = Restoring) { value, _ ->
                reveal = value.coerceIn(0f, 1f)
            }
        }
    }

    val dragModifier = Modifier.pointerInput(Unit) {
        val tracker = VelocityTracker()
        // How far the finger has carried the fold this gesture, in pixels: the page is placed
        // straight from it, on the event, with no coroutine in between to be a frame late.
        var travelled = 0f
        detectVerticalDragGestures(
            onDragStart = {
                restoreJob?.cancel()
                tracker.resetTracking()
                travelled = (1f - reveal) * foldTravel.floatValue
            },
            onDragCancel = { restore() },
            onDragEnd = {
                val velocity = tracker.calculateVelocity().y
                val folded = when {
                    velocity > FlingVelocity -> true
                    velocity < -FlingVelocity -> false
                    else -> reveal < FoldThreshold
                }
                if (folded) minimizing = true else restore()
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                travelled += dragAmount
                // The whole page hangs off this one number, so it is written here, on the event,
                // with nothing between the finger and the frame.
                val travel = foldTravel.floatValue
                if (travel > 0f) reveal = (1f - travelled / travel).coerceIn(0f, 1f)
            },
        )
    }

    val ground = MaterialTheme.colorScheme.background

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pageWidth = constraints.maxWidth.toFloat()
        val pageHeight = constraints.maxHeight.toFloat()
        // The gear ratio, measured rather than guessed: a finger that drags the picture's travel
        // covers the fold. Under the old fixed half-window factor this was the height of the
        // *picture*, not of the window, so on a phone with a 16:9 video a 110 dp drag folded the
        // whole page - the fold ran ahead of the hand and read as a jump.
        val density = LocalDensity.current
        val travelPx = with(density) {
            (pageHeight - CornerClearance.toPx() - MiniPlayerSide.toPx())
                .coerceAtLeast(pageHeight * FoldTravelFloor)
        }
        LaunchedEffect(travelPx) { foldTravel.floatValue = travelPx }

        // The picture: it shrinks and travels to the corner, rounded as it goes, and its own
        // height decides where the corner is so it lands exactly there.
        val playerModifier = dragModifier.then(
            Modifier.graphicsLayer {
                val aspect = VideoPageReveal.aspect.coerceIn(0.4f, 2.4f)
                // The corner's frame, from the rule it sizes itself by: long edge fixed, short one
                // following the picture. Folding into that exact frame means the handover is not
                // two windows swapping, it is one window that never moved.
                val cornerLong = MiniPlayerSide.toPx()
                val cornerWidth = if (aspect >= 1f) cornerLong else cornerLong * aspect
                val restScale = (cornerWidth / size.width).coerceIn(0.12f, 0.9f)
                val scale = restScale + (1f - restScale) * reveal
                scaleX = scale
                scaleY = scale
                val open = 1f - reveal
                val playerHeight = size.height
                val cornerX = CornerMargin.toPx()
                val cornerY = pageHeight - CornerClearance.toPx() - scale * playerHeight
                // Born where the little window was let go - usually its resting place, so
                // usually nothing at all.
                translationX = open * (cornerX - (1f - scale) * pageWidth / 2f) +
                    open * VideoPageReveal.openLiftX
                translationY = open * (cornerY - (1f - scale) * playerHeight / 2f) +
                    open * VideoPageReveal.openLiftY
                if (reveal < 1f) {
                    // The corner's own 16 dp at rest, opening out to the page's 24 dp.
                    shape = RoundedCornerShape((16f + 8f * reveal).dp)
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
                translationY = (1f - reveal) * size.height
            }
            .background(ground)

        // The page's own ground. Opaque until the page is most of the way folded, then gone: the
        // feed underneath is what the fold uncovers, not something that leaks through a page that
        // is still on screen.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = ((reveal - 0.1f) / 0.45f).coerceIn(0f, 1f) }
                .background(ground)
        )

        // The floating bar is drawn over the page it hides behind, so while the video owns the
        // window it reserves nothing: a page that padded for a bar that is not there would leave
        // a strip of its own ground at the bottom, which is exactly what the band was.
        CompositionLocalProvider(
            LocalBottomBarClearance provides 0.dp,
            // The video screen is a picture, not a page: no shapes behind it, on either side of
            // the fold.
            LocalPageBackdrop provides null,
        ) {
            content(playerModifier, infoModifier)
        }
    }
}
