package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/**
 * How much of the video page is showing: 1 is the open screen, 0 is the corner it folds into.
 *
 * The page writes this while it moves and the navigation bar reads it. The two are not in the same
 * composition - the bar belongs to the tabs, the page is drawn over them - so this is what lets one
 * gesture drive both: the bar rises out of the bottom edge as the picture goes down, instead of
 * appearing once the animation is already over.
 */
internal object VideoPageReveal {
    var progress by mutableFloatStateOf(1f)
}
