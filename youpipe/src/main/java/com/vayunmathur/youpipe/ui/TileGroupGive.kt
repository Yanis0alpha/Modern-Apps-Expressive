package com.vayunmathur.youpipe.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How much a held tile widens on each side, past the edges its group gave it. */
private val GiveGrowth = 5.dp

/** How much the rest of the group gives way while one of them is held. */
private val GiveShrink = 3.dp

/** Down: quick, so the tile answers the thumb. Back: with weight, so it settles instead of snapping. */
private val GiveIn = spring<Dp>(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
private val GiveBack = spring<Dp>(
    dampingRatio = 0.55f,
    stiffness = Spring.StiffnessLow,
    visibilityThreshold = 0.1.dp,
)

/**
 * How many connected tiles in the window are held down right now.
 *
 * A group is not an object here — tiles are written one after another by each screen, and a
 * screen should not have to hand them a group when the group is simply "the ones on this page" —
 * so the press is published for everyone and read by everyone. One tile down is enough to make
 * the rest give way, and the moment it is let go they all come back together.
 */
private object HeldTiles {
    var count by mutableIntStateOf(0)
}

/**
 * Makes one tile behave like a member of a connected group.
 *
 * Held down, the tile widens on both sides - it bleeds past the edges its group gave it rather
 * than reflowing the group - and every other tile in the window draws in a little, because a
 * connected group is one thing and pressing a part of it should be felt by the whole. Let go, and
 * everything springs back through its rest size.
 *
 * The press is watched here, on the pointer, rather than taken from the tile's own click: the
 * clickable keeps its ripple and its timing, this only listens for the down and the up and never
 * consumes either.
 */
@Composable
internal fun Modifier.tileGroupGive(): Modifier {
    val pressed = remember { mutableStateOf(false) }
    DisposableEffect(pressed.value) {
        if (pressed.value) HeldTiles.count++
        onDispose { if (pressed.value) HeldTiles.count = (HeldTiles.count - 1).coerceAtLeast(0) }
    }
    val anyHeld = HeldTiles.count > 0
    val give by animateDpAsState(
        targetValue = when {
            pressed.value -> GiveGrowth
            anyHeld -> -GiveShrink
            else -> 0.dp
        },
        animationSpec = if (pressed.value) GiveIn else GiveBack,
        label = "tileGive",
    )
    val watch = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            pressed.value = true
            waitForUpOrCancellation()
            pressed.value = false
        }
    }
    return watch.then(Modifier.groupGive(give))
}

/**
 * Widens ([give] positive) or narrows (negative) what follows, without moving the group it is in.
 *
 * The child is measured with the grown width and placed half of the growth to the left, so the
 * tile's own sides are what move: the group's padding, its neighbours' slots and the scroll height
 * all stay exactly where they were. Narrowing is the same subtraction the other way round.
 */
private fun Modifier.groupGive(give: Dp): Modifier {
    if (give.value == 0f) return this
    return layout { measurable, constraints ->
        val bleed = give.roundToPx()
        val own = constraints.maxWidth
        val fixed = constraints.hasFixedWidth
        val child = if (fixed) {
            val target = (own + 2 * bleed).coerceAtLeast(0)
            measurable.measure(constraints.copy(minWidth = target, maxWidth = target))
        } else {
            measurable.measure(constraints)
        }
        layout(own, child.height) { child.place(if (fixed) -bleed else 0, 0) }
    }
}
