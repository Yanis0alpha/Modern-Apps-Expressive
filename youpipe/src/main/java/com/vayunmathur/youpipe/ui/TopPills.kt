package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconNavigation
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.Route

/** How big a control of the bar is: the pill, and the room it needs over the status bar. */
private val PillSize = 48.dp

/**
 * What a detail page has at its top now: no band, just its controls, each floating in a pill.
 *
 * A pushed page used to open with a full-width bar across the window - a strip of the page's
 * height spent on one arrow and a title, tinted a different tone from everything under it so it
 * read as a piece of the system rather than of the app. The controls are what the page actually
 * needs; each one floats on the page's own ground now, lifted by a shadow instead of a band, and
 * the content passes underneath them.
 *
 * [start] is the way out, [centre] the page's name (or a count, while selecting), [end] the one
 * destructive thing a page can do. Anything absent is simply not there - no reserved space, no
 * empty slot.
 */
@Composable
internal fun TopPillBar(
    start: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    centre: (@Composable () -> Unit)? = null,
    end: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Box(Modifier.align(Alignment.CenterStart)) { start() }
        if (centre != null) {
            // Clear of the pills either side, so a long name shortens instead of running under
            // the arrow that leaves the page.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = PillSize + Spacing.md),
            ) {
                centre()
            }
        }
        if (end != null) Box(Modifier.align(Alignment.CenterEnd)) { end() }
    }
}

/**
 * One control of a [TopPillBar]: a circle on the container tone, lifted off the page by its
 * shadow rather than by a band behind it.
 */
@Composable
internal fun PillIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(PillSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * The way out, in a pill.
 *
 * The arrow keeps its own ripple inside the circle rather than the circle swallowing the tap, so
 * it is the same control it was in the bar - only floating.
 */
@Composable
internal fun BackPill(backStack: NavBackStack<Route>, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(PillSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        IconNavigation(backStack, Modifier.fillMaxSize())
    }
}
