package com.vayunmathur.youpipe.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.Spacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How far a corner can be pinched down to, and blown up to, by dragging it after a long press. */
internal val MiniPlayerMinSide = 96.dp
internal val MiniPlayerMaxSide = 280.dp

/** How far down the corner has to be dragged before letting go closes it. */
internal val MiniPlayerDismissDistance = 56.dp

/**
 * How far up it has to be carried before letting go opens the video again.
 *
 * Close to the dismiss distance on purpose: the two are the same gesture read backwards, and a
 * window that is 96 dp tall cannot be asked for a 110 dp pull - that is longer than the window
 * itself, so an ordinary swipe always fell short and simply settled back, which read as "swiping
 * up does nothing". A flick upwards opens it whatever the distance, the way a flick down closes it.
 */
internal val MiniPlayerOpenDistance = 64.dp

/** How far past the dismiss point the corner may be dragged down while the finger is still on it. */
private const val MiniPlayerDragDownCap = 3f

/**
 * How fast, in pixels a second, a flick has to be to decide on its own.
 *
 * The same figure the page's own fold uses for the same reason: below it, a gesture is someone
 * placing the window, and only distance should speak; above it, the finger has already said what
 * it wants and asking for a distance as well is asking the user to do it twice.
 */
private const val MiniPlayerFlingVelocity = 1_100f

/**
 * What the corner is lifted by on the right-hand side so it does not sit on the search button,
 * which is pinned to the same corner: the button's own side, and a gap above it.
 */
internal val MiniPlayerFabClearance = 56.dp + Spacing.lg

/** What a finger is doing on the corner. Decided once - when the slop is crossed, or when the
 *  press is held - and kept for the rest of the gesture. */
private enum class Mode { None, Move, Resize }

/**
 * Which way a free drag runs. Decided with the mode, from the direction the finger actually took.
 *
 * Both axes at once is what made a swipe upwards drift sideways: a thumb's vertical swipe is never
 * exactly vertical, so the small horizontal part moved the window while the vertical part folded it,
 * and the window zig-zagged under the finger. A drag is one direction here, and the other axis stays
 * where the window already was.
 */
private enum class Axis { Vertical, Horizontal }

/**
 * Everything a finger can do to the corner, as one gesture.
 *
 * Separate detectors would fight over the same drags - a resize that begins with a long press is
 * also a drag, and that drag's direction is only read when it ends - so the mode is decided once,
 * by whatever the finger does first, and nothing else is consulted afterwards.
 *
 * | finger | means |
 * | --- | --- |
 * | tap | play or pause, as a tap on any picture does |
 * | drag across | the window follows along the bottom, then settles on the nearer edge |
 * | drag up or down | one axis only: up unfolds the video, down puts the window away |
 * | drag down, then let go | past [MiniPlayerDismissDistance] it closes instead of settling |
 * | drag up, then let go | past [MiniPlayerOpenDistance], or flicked, the video opens again |
 * | long press, then drag | resize, away from the anchored corner or towards it |
 *
 * The state it moves is handed in rather than captured, so the gesture keeps working across
 * recompositions while it is in progress.
 */
@Suppress("LongParameterList")
internal fun Modifier.cornerGestures(
    gestureKey: Any?,
    offsetX: Animatable<Float, AnimationVector1D>,
    liftY: Animatable<Float, AnimationVector1D>,
    dragY: Animatable<Float, AnimationVector1D>,
    /** The finger's own offset, written on the event rather than from a coroutine. */
    dragDx: MutableFloatState,
    dragDy: MutableFloatState,
    sizeScale: MutableState<Float>,
    onRight: MutableState<Boolean>,
    widthPx: State<Float>,
    maxX: State<Float>,
    /** The highest the window may be carried, as a negative translationY. */
    minY: State<Float>,
    scope: CoroutineScope,
    onTap: () -> Unit,
    onClose: () -> Unit,
    onOpen: () -> Unit,
): Modifier = pointerInput(gestureKey) {
    // Let go of anywhere and it flies to the nearer side edge - and, on the right, lifts clear of
    // the search button - while whatever height the finger left it at unwinds.
    fun settle() {
        scope.launch {
            val right = offsetX.value + dragDx.floatValue > maxX.value / 2f
            onRight.value = right
            launch { liftY.animateTo(if (right) -MiniPlayerFabClearance.toPx() else 0f) }
            launch { dragY.animateTo(0f) }
            launch { animate(dragDx.floatValue, 0f) { value, _ -> dragDx.floatValue = value } }
            launch { animate(dragDy.floatValue, 0f) { value, _ -> dragDy.floatValue = value } }
            offsetX.animateTo(if (right) maxX.value else 0f)
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        // Per gesture: a tracker carried over from the last one would decide this flick on the
        // previous finger's speed.
        val tracker = VelocityTracker()
        var mode = Mode.None
        var axis = Axis.Vertical
        var dxTotal = 0f
        var dyTotal = 0f
        // The whole gesture's vertical travel, kept here rather than read back from dragY: dragY is
        // written from a coroutine per event, so at the moment the finger lifts it can still be a
        // frame behind - and the fold is decided on it.
        var dyTravel = 0f
        var resizeBaseWidth = widthPx.value
        var resizeBaseScale = sizeScale.value
        var resizeGrowth = 0f
        var lastX = down.position.x
        var lastY = down.position.y
        val slop = viewConfiguration.touchSlop
        val longPressMs = viewConfiguration.longPressTimeoutMillis
        val dismissAt = MiniPlayerDismissDistance.toPx()
        val openAt = MiniPlayerOpenDistance.toPx()
        val minWidthPx = MiniPlayerMinSide.toPx()
        val maxWidthPx = MiniPlayerMaxSide.toPx()
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                val velocity = tracker.calculateVelocity().y
                when (mode) {
                    Mode.None -> onTap()
                    Mode.Move -> when {
                        // A flick decides either way, whatever distance it covered: up is the way
                        // back into the video, down is making it go away.
                        velocity < -MiniPlayerFlingVelocity -> onOpen()
                        velocity > MiniPlayerFlingVelocity -> onClose()
                        -dyTravel > openAt -> onOpen()
                        dyTravel > dismissAt -> onClose()
                        else -> settle()
                    }
                    Mode.Resize -> Unit
                }
                break
            }
            val dx = change.position.x - lastX
            val dy = change.position.y - lastY
            lastX = change.position.x
            lastY = change.position.y
            tracker.addPosition(change.uptimeMillis, change.position)
            dyTravel += dy
            if (mode == Mode.None) {
                dxTotal += dx
                dyTotal += dy
                if (change.uptimeMillis - down.uptimeMillis >= longPressMs) {
                    mode = Mode.Resize
                    resizeBaseWidth = widthPx.value
                    resizeBaseScale = sizeScale.value
                    resizeGrowth = 0f
                } else if (abs(dxTotal) > slop || abs(dyTotal) > slop) {
                    // The direction the finger took decides what this drag means, once, for the
                    // rest of it: a mostly vertical finger folds or unfolds, a mostly horizontal
                    // one carries the window along the bottom.
                    axis = if (abs(dyTotal) >= abs(dxTotal)) Axis.Vertical else Axis.Horizontal
                    mode = Mode.Move
                }
            }
            if (mode == Mode.None) continue
            change.consume()
            when (mode) {
                // Written straight into the state the frame reads: no coroutine between the finger
                // and the window, so there is nothing left to catch up when the finger lifts.
                Mode.Move -> when (axis) {
                    Axis.Vertical -> {
                        val base = liftY.value + dragY.value
                        val total = (base + dragDy.floatValue + dy).coerceIn(
                            minY.value.coerceAtMost(0f),
                            dismissAt * MiniPlayerDragDownCap,
                        )
                        dragDy.floatValue = total - base
                    }
                    Axis.Horizontal -> {
                        val x = (offsetX.value + dragDx.floatValue + dx).coerceIn(0f, maxX.value)
                        dragDx.floatValue = x - offsetX.value
                    }
                }
                else -> {
                    // Away from the anchored corner grows it: rightwards on the left-hand side,
                    // leftwards on the right-hand one, and upwards either way.
                    val away = if (onRight.value) -dx else dx
                    resizeGrowth += (away - dy) / 2f
                    val target = (resizeBaseWidth + resizeGrowth).coerceIn(minWidthPx, maxWidthPx)
                    if (resizeBaseWidth > 0f) {
                        sizeScale.value = resizeBaseScale * target / resizeBaseWidth
                    }
                }
            }
        }
    }
}
