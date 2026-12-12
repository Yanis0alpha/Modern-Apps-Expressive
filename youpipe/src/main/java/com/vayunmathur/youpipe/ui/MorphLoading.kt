package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.ContainedLoadingIndicator
import com.vayunmathur.library.ui.MaterialTheme

/**
 * How big the app draws its loading indicator.
 *
 * The M3 expressive indicator is small by default because it is meant to sit beside a line of
 * text; standing in for a whole screen it has to be big enough to read as "working on it" from a
 * glance across a room.
 */
private val LoadingSize = 64.dp

/**
 * The app's "working on it": the M3 morphing indicator on its own container.
 *
 * It is the expressive loading indicator - a shape that keeps turning into another shape - rather
 * than a spinning arc, so a wait in this app looks like the rest of it: shapes, not spinners.
 *
 * Contained rather than bare, because it is drawn over the feed's black and over tiles rather
 * than inside a bar, and a bare indicator would have no contrast against either.
 */
@Composable
internal fun MorphLoading(
    modifier: Modifier = Modifier,
    /** Smaller where it stands in for a pull, rather than for a whole screen. */
    size: Dp = LoadingSize,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
) {
    ContainedLoadingIndicator(
        modifier = modifier.size(size),
        containerColor = containerColor,
        indicatorColor = indicatorColor,
    )
}

/**
 * [MorphLoading], centred in the space it is given: what a page shows while it has nothing to
 * show yet.
 */
@Composable
internal fun MorphLoadingPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        MorphLoading()
    }
}
