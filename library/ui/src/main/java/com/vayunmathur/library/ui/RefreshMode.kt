package com.vayunmathur.library.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What a page does when it is pulled down to refresh it.
 *
 * Two answers, and the difference is where the eye is. [Follow] takes the whole page with the
 * finger and puts it back: the pull reads as *moving* what is on screen. [Elastic] leaves the page
 * where it is and only gives in its own height, so the top edge never leaves the top of the
 * window and the page — the video's thumbnail, the first card — is still the first thing under
 * the thumb when the finger comes off, springing back with a bounce rather than sliding up.
 *
 * Kept as a value rather than a boolean so a third answer can arrive without renaming anything,
 * and so the stored preference is a name a person can read (`follow`, `elastic`) instead of a bit.
 */
enum class RefreshMode(val id: String) {
    /** The content travels with the pull and settles back when it is let go. */
    Follow("follow"),

    /** The content keeps its top edge, stretches from it, and springs back. */
    Elastic("elastic"),
    ;

    companion object {
        val Default = Follow

        fun from(id: String?): RefreshMode = entries.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * The mode every pull-to-refresh in the app answers the finger with.
 *
 * Held here rather than passed through every scaffold: the choice is a property of the app, not of
 * a screen, and a scaffold that had to be told its mode would leave every new page to remember a
 * default. Widget and preview code that provides nothing still gets [RefreshMode.Default].
 */
val LocalRefreshMode = staticCompositionLocalOf { RefreshMode.Default }
