package com.vayunmathur.library.util

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.math.abs

/** Where one item sits in its bar, in the bar row's own coordinates. */
internal data class FloatingBarSlot(
    val left: Float,
    val right: Float,
    val selected: Boolean,
) {
    val centre: Float get() = (left + right) / 2f
}

/** How much of a push past either end of the bar the pill actually takes, the rest resisted. */
private const val OverStretchResistance = 0.3f

/** How wide the pill grows per unit of over-stretch: the elastic that gives at both ends. */
internal const val PillOverStretch = 0.25f

/** How much bigger the pill is while it is carried, so it reads as lifted off the bar. */
internal const val PillLift = 1.06f

/**
 * The floating bar's pill while it is in someone's hand.
 *
 * The bar itself is a row of items that know nothing of each other; this is the one place they
 * meet, and it exists for a single gesture: press and hold the selected pill, and it comes off
 * the bar and travels under the finger until it is let go over another tab.
 *
 * Items report where they are (in the row's coordinates) and whether they are the selected one;
 * the bar runs the gesture and asks this for the pill's position and for the tab it is over. None
 * of it is state the app has to hold: a drag is at most a second long and dies with the screen.
 *
 * The travel stops at the ends of the row rather than running off it, but stops *softly*: past the
 * last item the pill keeps a fifth of the push and stretches by it, so the end of the bar reads
 * as the end of an elastic rather than as a wall the finger hits.
 */
@Stable
internal class FloatingBarState {

    /** Every item that has been laid out, by the key it was given at birth. */
    internal val slots = mutableStateMapOf<Any, FloatingBarSlot>()

    /** What each item does when it is chosen, so the drag can choose one without a click. */
    internal val clicks = mutableMapOf<Any, () -> Unit>()

    /** True from the long press that lifts the pill until the finger is up. */
    var dragging by mutableStateOf(false)
        private set

    /** The item whose pill is off the bar. */
    var grabbed by mutableStateOf<Any?>(null)
        private set

    /** The item the pill would land on if the finger came up now. */
    var target by mutableStateOf<Any?>(null)
        private set

    /** The centre of the pill, in the row's coordinates. */
    var centre by mutableFloatStateOf(0f)
        private set

    /** How far past an end the pill is being pushed: -1 at the left end, 1 at the right. */
    var overStretch by mutableFloatStateOf(0f)
        private set

    /** Where the grabbed pill started, so every frame only has to say how far it has moved. */
    var grabLeft by mutableFloatStateOf(0f)
        private set

    /** How wide the grabbed pill is: the pill is as wide as the tab's name makes it. */
    var grabWidth by mutableFloatStateOf(0f)
        private set

    /** The middle of the pill at rest. */
    val grabCentre: Float get() = grabLeft + grabWidth / 2f

    /** Lifts the pill if [at] lands on the selected one. Returns whether it was taken. */
    internal fun grab(at: Float): Boolean {
        val held = slots.entries.firstOrNull { it.value.selected } ?: return false
        if (at < held.value.left || at > held.value.right) return false
        grabbed = held.key
        grabLeft = held.value.left
        grabWidth = held.value.right - held.value.left
        centre = grabCentre
        target = held.key
        overStretch = 0f
        dragging = true
        return true
    }

    /** Moves the pill by [by]. [onTargetChanged] fires when the tab under it changes. */
    internal fun move(by: Float, onTargetChanged: () -> Unit) {
        if (!dragging) return
        val ordered = slots.entries.sortedBy { it.value.left }.map { it.value }
        if (ordered.isEmpty()) return
        val half = grabWidth / 2f
        val first = ordered.first().left + half
        val last = ordered.last().right - half
        val wanted = centre + by
        when {
            wanted < first -> {
                val push = first - wanted
                centre = first - push * OverStretchResistance
                overStretch = -(push / (grabWidth.coerceAtLeast(1f)))
            }
            wanted > last -> {
                val push = wanted - last
                centre = last + push * OverStretchResistance
                overStretch = push / (grabWidth.coerceAtLeast(1f))
            }
            else -> {
                centre = wanted
                overStretch = 0f
            }
        }
        overStretch = overStretch.coerceIn(-1f, 1f)
        val next = slotAt(centre)
        if (next != target) {
            target = next
            onTargetChanged()
        }
    }

    /** Puts the pill down. Returns the click to run, when it landed somewhere new. */
    internal fun release(): (() -> Unit)? {
        if (!dragging) return null
        val landed = target
        val click = if (landed != null && landed != grabbed) clicks[landed] else null
        clear()
        return click
    }

    /** The gesture was taken away from the bar: the pill goes home and nothing is chosen. */
    internal fun cancel() = clear()

    private fun clear() {
        dragging = false
        grabbed = null
        target = null
        overStretch = 0f
        centre = 0f
    }

    /** The item under [x], or the nearest one when [x] sits between two. */
    private fun slotAt(x: Float): Any? {
        val entries = slots.entries.sortedBy { it.value.left }
        if (entries.isEmpty()) return null
        entries.firstOrNull { x >= it.value.left && x <= it.value.right }?.let { return it.key }
        return entries.minByOrNull { abs(it.value.centre - x) }?.key
    }
}

/**
 * The bar a floating item is in, or null when an item is drawn outside one (a preview, a test).
 *
 * An item reads it to know whether it is the one being carried, and writes its place and its click
 * into it. Nothing else in the app has to know the pill can be dragged.
 */
internal val LocalFloatingBarState = staticCompositionLocalOf<FloatingBarState?> { null }
