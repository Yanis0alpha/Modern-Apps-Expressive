package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What the feed tells the chrome above it, from outside any single composition.
 *
 * Scrolling down hides the navigation bar and lifts a way back to the top above the search
 * button; scrolling up brings both back. The feed knows where it is scrolled to, the bar belongs
 * to the tabs and the buttons to the feed's page - three different owners for one gesture - so the
 * direction is published here and the bar's own movement is published back, which is what lets the
 * corner player and the buttons descend into the space the bar leaves.
 */
internal object FeedChrome {
    /** True while the feed is running down: the bar has no business being on screen. */
    var barHidden by mutableStateOf(false)

    /** How much of the bar is showing, 0..1, published by whoever is animating it. */
    var barFraction by mutableFloatStateOf(1f)
}
