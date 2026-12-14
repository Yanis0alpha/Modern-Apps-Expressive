package com.vayunmathur.youpipe.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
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
 * Further than the dismiss distance on purpose: the corner can be parked anywhere in the window,
 * so a small lift is someone moving their window, and only a decisive pull upwards is someone
 * asking for the video back. Let go short of this and the window simply settles where it was let
 * go, exactly as it always did.
 */
internal val MiniPlayerOpenDistance = 110.dp

/** How far past the dismiss point the corner may be dragged down while the finger is still on it. */
private const val MiniPlayerDragDownCap = 3f

/**
 * What the corner is lifted by on the right-hand side so it does not sit on the search button,
 * which is pinned to the same corner: the button's own side, and a gap above it.
 */
internal val MiniPlayerFabClearance = 56.dp + Spacing.lg

/** What a finger is doing on the corner. Decided once - when the slop is crossed, or when the
 *  press is held - and kept for the rest of the gesture. */
private enum class Mode { None, Move, Resize }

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
 * | drag | free: the window follows the finger in every direction, then settles on the nearer edge |
 * | drag down, then let go | past [MiniPlayerDismissDistance] it closes instead of settling |
 * | drag up, then let go | past [MiniPlayerOpenDistance] the video opens again, full screen |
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
            val right = offsetX.value > maxX.value / 2f
            onRight.value = right
            launch { liftY.animateTo(if (right) -MiniPlayerFabClearance.toPx() else 0f) }
            launch { dragY.animateTo(0f) }
            offsetX.animateTo(if (right) maxX.value else 0f)
        }
    }

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        var mode = Mode.None
        var dxTotal = 0f
        var dyTotal = 0f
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
                when (mode) {
                    Mode.None -> onTap()
                    Mode.Move -> when {
                        dragY.value > dismissAt -> onClose()
                        // Upwards is the way back into the video: the same drag that folds the
                        // screen down to the corner, read the other way.
                        dragY.value < -openAt -> onOpen()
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
            if (mode == Mode.None) {
                dxTotal += dx
                dyTotal += dy
                if (change.uptimeMillis - down.uptimeMillis >= longPressMs) {
                    mode = Mode.Resize
                    resizeBaseWidth = widthPx.value
                    resizeBaseScale = sizeScale.value
                    resizeGrowth = 0f
                } else if (abs(dxTotal) > slop || abs(dyTotal) > slop) {
                    // Any direction is the same drag now: the window is free while the finger is
                    // down, and the vertical part is only read again when it comes up.
                    mode = Mode.Move
                }
            }
            if (mode == Mode.None) continue
            change.consume()
            when (mode) {
                Mode.Move -> scope.launch {
                    offsetX.snapTo((offsetX.value + dx).coerceIn(0f, maxX.value))
                    dragY.snapTo(
                        (dragY.value + dy).coerceIn(
                            minY.value.coerceAtMost(0f),
                            dismissAt * MiniPlayerDragDownCap,
                        )
                    )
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
