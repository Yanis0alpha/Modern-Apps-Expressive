package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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

    /**
     * The picture's shape, as the player measures it. The corner is built from the same ratio -
     * its long edge fixed, its short one following the picture - so the page can fold into the
     * corner's exact frame instead of into an approximation of it, which is the difference between
     * the two windows looking like one window and looking like two.
     */
    var aspect by mutableFloatStateOf(16f / 9f)

    /**
     * Whether the page's player has painted anything yet. The way in has the same problem as the
     * way out, in reverse: a surface takes a moment to arrive, and a black rectangle where the
     * video is going to be is the same hole the fold used to end in.
     */
    var rendered by mutableStateOf(false)

    /**
     * Where the little window was when it was pulled open, in pixels from where it usually rests.
     *
     * A window carried somewhere and then opened cannot be replaced by a page that starts at the
     * window's resting place: that is the one thing a fold back out of the corner must not do. The
     * page is born folded into the corner, so it only has to be told where that corner was.
     */
    var openLiftX by mutableFloatStateOf(0f)
    var openLiftY by mutableFloatStateOf(0f)
}
