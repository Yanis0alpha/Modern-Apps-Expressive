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

/** Where one blob of the pill is, in the bar row's own coordinates. */
internal data class PillShape(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val centre: Float get() = left + width / 2f
}

/** How much of a push past either end of the bar becomes extra width instead of travel. */
internal const val EndStretch = 0.45f

/** How far a pill pressed against an end may stretch, as a fraction of its own size. */
internal const val MaxEndStretch = 0.9f

/**
 * The floating bar's pill while it is in someone's hand.
 *
 * The bar is a row of items that know nothing of each other; this is where they meet, and it
 * exists for one gesture: press the selected pill and it comes off, travels along the bar under
 * the finger, and lands on whichever tab it is let go over.
 *
 * The pill is **behind** the icons and moves alone: no icon ever travels with it, because what is
 * being carried is the light, not the furniture. What it *is* changes as it goes - over a tab whose
 * name is open it takes that tab's whole shape, icon and name, so the light wraps the word it is
 * showing; off a tab it draws itself in to a ball. The row is free to re-flow around it: that is
 * what lets one name be open at a time without the bar growing.
 *
 * It never leaves the bar either: pressed against either end, a ball stops and gives in width
 * instead, the way a band does.
 */
@Stable
internal class FloatingBarState {

    /** Every item that has been laid out, by the key it was given at birth. */
    internal val slots = mutableStateMapOf<Any, FloatingBarSlot>()

    /** What each item does when it is chosen, so a drag can choose one without a click. */
    internal val clicks = mutableMapOf<Any, () -> Unit>()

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
        // shape to a ball, and it has to do that around the thing it is picking up.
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

    /**
     * Whether [key] should open its name while the pill is off the bar.
     *
     * The tab the pill came from keeps its name shut: it is the one that gave the space. Every
     * other tab the pill reaches opens its name in the row, in the room the first one freed, so
     * the bar stays exactly as wide as it was and the reveal is something the row does rather
     * than a caption bought in from outside.
     */
    internal fun isRevealed(key: Any): Boolean = dragging && target == key && key != grabbed

    /**
     * Where the pill wants to be: the selected tab's own shape at rest, the shape of the tab it
     * is over in the hand, a ball between tabs.
     *
     * Taking the whole tab - icon and name - is what makes the light wrap the word it is
     * revealing instead of sitting under it like a coin. The moment the pill is between tabs it
     * draws itself back in to a ball, and past the first or last tab it stops and stretches
     * instead, keeping its outer edge on the bar's, so it is never seen outside the bar it
     * belongs to.
     */
    internal fun pillTarget(): PillShape {
        val ordered = slots.entries.sortedBy { it.value.left }
        if (ordered.isEmpty()) return PillShape(0f, 0f, 0f, 0f)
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
            val hovered = target?.let { slots[it] }
            if (hovered == null || target == grabbed) return PillShape(left, first.top, width, size)
            // How much of the tab the pill has taken. Measured from the icon's own middle, not the
            // tab's: the name opens to one side, and a shape that widened as a word arrived would
            // shrink again the moment the word moved the middle it was measuring from.
            val anchor = hovered.left + size / 2f
            val settle = (1f - abs(finger - anchor) / (size * 1.1f)).coerceIn(0f, 1f)
            if (settle <= 0f) return PillShape(left, first.top, width, size)
            val slotWidth = hovered.right - hovered.left
            return PillShape(
                left = left + (hovered.left - left) * settle,
                top = first.top,
                width = width + (slotWidth - width) * settle,
                height = size,
            )
        }
        val held = ordered.firstOrNull { it.value.selected }?.value
            ?: return PillShape(0f, 0f, 0f, 0f)
        return PillShape(held.left, held.top, held.right - held.left, held.height)
    }

    private fun clear() {
        dragging = false
        grabbed = null
        target = null
        finger = 0f
    }

    /**
     * The item under [x], or the nearest one when [x] sits between two.
     *
     * Staying where it is takes a margin: names open and close as the pill passes, the row
     * re-flows, and a tab that was nearest a moment ago is not necessarily nearest now. Without
     * the margin the target would flicker between two tabs whose labels are trading places,
     * opening and closing names the finger never asked for.
     */
    private fun slotAt(x: Float): Any? {
        val entries = slots.entries.sortedBy { it.value.left }
        if (entries.isEmpty()) return null
        val nearest = entries.firstOrNull { x >= it.value.left && x <= it.value.right }
            ?: entries.minByOrNull { abs(it.value.centre - x) }
            ?: return null
        val held = entries.firstOrNull { it.key == target }
        if (held == null || held.key == nearest.key) return nearest.key
        val margin = held.value.height * 0.35f
        return if (abs(nearest.value.centre - x) + margin < abs(held.value.centre - x)) {
            nearest.key
        } else {
            held.key
        }
    }
}

/**
 * The bar a floating item is in, or null when an item is drawn outside one (a preview, a test).
 *
 * An item reads it to know whether the pill is over it, and writes its place, its click and its
 * name into it. Nothing else in the app has to know the pill can be dragged.
 */
internal val LocalFloatingBarState = staticCompositionLocalOf<FloatingBarState?> { null }
