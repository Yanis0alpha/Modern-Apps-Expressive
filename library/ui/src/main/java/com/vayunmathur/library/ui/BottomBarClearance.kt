package com.vayunmathur.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp

/**
 * How much a page must leave at its bottom edge for a navigation bar drawn *over* it rather than
 * above it - the floating presentation, where the pill sits on the page instead of taking a band
 * of window below it.
 *
 * Zero by default, and zero is correct for a docked bar: it reserves its own space through the
 * scaffold, so a page that also padded for it would leave a hole. The host that draws the floating
 * bar provides the value once; every scaffold in this library adds it to the bottom padding it
 * hands its content, so a page's last row can be scrolled clear of the pill instead of coming to
 * rest under it - the pill hides buttons, not the other way round.
 */
val LocalBottomBarClearance = compositionLocalOf { 0.dp }

/** The pad a page returns, grown at the bottom by [LocalBottomBarClearance]. */
@Composable
internal fun PaddingValues.withBottomBarClearance(): PaddingValues {
    val extra = LocalBottomBarClearance.current
    if (extra == 0.dp) return this
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding() + extra,
    )
}

/**
 * A scaffold's floating button, raised clear of [LocalBottomBarClearance].
 *
 * The button is drawn by the scaffold at the bottom of the window, which is exactly where a
 * floating navigation bar sits - so a page with a floating bar would put its button under the
 * pill. Raising the slot rather than the page keeps the button where it belongs on a compact
 * window and leaves it alone everywhere the clearance is zero.
 */
@Composable
internal fun LiftedFloatingActionButton(content: @Composable () -> Unit) {
    val clearance = LocalBottomBarClearance.current
    if (clearance > 0.dp) {
        Box(Modifier.padding(bottom = clearance)) { content() }
    } else {
        content()
    }
}
