package com.vayunmathur.library.util

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.abs

/** Where one item sits in its bar, in the bar row's own coordinates. */
internal data class FloatingBarSlot(
    val left: Float,
    val right: Float,
    val top: Float,
    val height: Float,
    val selected: Boolean,
) {
    val centre: Float get() = (left + right) / 2f
}

/** Where the pill is, in the bar row's own coordinates. */
internal data class PillGeometry(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val centre: Float get() = left + width / 2f
}

/** How much of a push past either end of the bar becomes extra width instead of travel. */
internal const val EndStretch = 0.45f

/** How far a pill pressed against an end may stretch, as a fraction of its own size. */
internal const val MaxEndStretch = 0.9f

/** How much bigger the pill is while it is carried: 5%, the difference between in and over. */
internal const val PillLift = 0.05f

/**
 * The floating bar's pill while it is in someone's hand.
 *
 * The bar is a row of items that know nothing of each other; this is where they meet, and it
 * exists for one gesture: press the selected pill and it comes off, travels along the bar under
 * the finger, and lands on whichever tab it is let go over.
 *
 * The pill is **behind** the icons and moves alone - the tabs never move because of it, which is
 * the whole point: what is being carried is the light, not the furniture. Free of the tab that
 * held it, the pill takes the size of a tab rather than the width of a name, and it never leaves
 * the bar: pressed against either end it stops and gives in width instead, the way a band does.
 *
 * Items report their place and keep their own names; the bar runs the gesture and asks this where
 * the pill is and which tab it is over.
 */
@Stable
internal class FloatingBarState {

    /** Every item that has been laid out, by the key it was given at birth. */
    internal val slots = mutableStateMapOf<Any, FloatingBarSlot>()

    /** What each item does when it is chosen, so a drag can choose one without a click. */
    internal val clicks = mutableMapOf<Any, () -> Unit>()

    /** What each item is called, so the pill can say the name it is over. */
    internal val names = mutableMapOf<Any, String>()

    /** True from the long press that lifts the pill until the finger is up. */
    var dragging by mutableStateOf(false)
        private set

    /** The item the pill was taken from. */
    var grabbed by mutableStateOf<Any?>(null)
        private set

    /** The item the pill would land on if the finger came up now. */
    var target by mutableStateOf<Any?>(null)
        private set

    /** How far along the bar the pill has been pulled, in the row's coordinates. */
    var finger by mutableFloatStateOf(0f)
        private set

    /** Lifts the pill if [at] lands on the selected one. Returns whether it was taken. */
    internal fun grab(at: Float): Boolean {
        val held = slots.entries.firstOrNull { it.value.selected } ?: return false
        if (at < held.value.left || at > held.value.right) return false
        grabbed = held.key
        // On the icon, not on the middle of the tab: the pill is about to shrink from a name-wide
        // shape to an icon-wide one, and it has to do that around the thing it is picking up.
        finger = held.value.left + held.value.height / 2f
        target = held.key
        dragging = true
        return true
    }

    /** Pulls the pill to [by] further along. [onTargetChanged] fires when the tab changes. */
    internal fun move(by: Float, onTargetChanged: () -> Unit) {
        if (!dragging) return
        finger += by
        val next = slotAt(finger)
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

    /** The gesture was taken away: the pill goes home and nothing is chosen. */
    internal fun cancel() = clear()

    /** Whether [key] is the tab the pill is currently over, and so should light up. */
    internal fun isTarget(key: Any): Boolean = dragging && target == key

    /** The name to show for the tab under the pill, while the pill is off the bar. */
    internal fun captionName(): String? = if (dragging) target?.let { names[it] } else null

    /**
     * Where the pill is: the selected tab's own shape at rest, a tab-sized pod in the hand.
     *
     * Carried, it is exactly as wide as a tab is tall - a circle around one icon - so that it
     * reads as the light passing under the icons rather than as a second row of them. Pushed past
     * the first or the last tab it stops and stretches instead, keeping its outer edge on the
     * bar's, so the pill is never seen outside the bar it belongs to.
     */
    internal fun pill(): PillGeometry {
        val ordered = slots.entries.sortedBy { it.value.left }
        if (ordered.isEmpty()) return PillGeometry(0f, 0f, 0f, 0f)
        val first = ordered.first().value
        if (dragging) {
            val last = ordered.last().value
            val size = first.height
            var left = finger - size / 2f
            var width = size
            val minLeft = first.left
            val maxLeft = last.right - size
            when {
                left < minLeft -> {
                    val extra = ((minLeft - left) * EndStretch).coerceAtMost(size * MaxEndStretch)
                    left = minLeft
                    width = size + extra
                }
                left > maxLeft -> {
                    val extra = ((left - maxLeft) * EndStretch).coerceAtMost(size * MaxEndStretch)
                    left = maxLeft - extra
                    width = size + extra
                }
            }
            return PillGeometry(left, first.top, width, size)
        }
        val held = ordered.firstOrNull { it.value.selected }?.value
            ?: return PillGeometry(0f, 0f, 0f, 0f)
        return PillGeometry(held.left, held.top, held.right - held.left, held.height)
    }

    private fun clear() {
        dragging = false
        grabbed = null
        target = null
        finger = 0f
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
 * An item reads it to know whether the pill is over it, and writes its place, its click and its
 * name into it. Nothing else in the app has to know the pill can be dragged.
 */
internal val LocalFloatingBarState = staticCompositionLocalOf<FloatingBarState?> { null }
