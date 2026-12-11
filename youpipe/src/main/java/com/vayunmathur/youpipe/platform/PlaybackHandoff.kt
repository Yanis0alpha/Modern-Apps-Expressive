package com.vayunmathur.youpipe.platform

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf

/**
 * The hand-over between the video screen and the small player on the home screen.
 *
 * Playback lives in [PlaybackService], but the screen's controller is what keeps it alive: on
 * dispose it stops the player unless the app is in picture-in-picture. Minimising used to mean
 * "leaving the video", so that was right. It is no longer the only way out - a video can shrink
 * into the corner and keep playing - so the screen has to say so before it goes, and the small
 * player has to exist before the screen's controller lets go.
 *
 * Process-wide and written on the main thread only, like the rest of the playback plumbing:
 * [handOff] immediately before the pop, [consume] exactly once in the screen's dispose.
 */
object PlaybackHandoff {

    private var handedOff = false

    /**
     * Whether the corner player should be holding a controller right now.
     *
     * True from the moment the video screen starts folding until a video screen is opened again.
     * It is not "for the life of the process" on purpose: the corner is a second controller on
     * the same session, and while a full-screen player is up there is no reason for a second one
     * to be connected to it.
     */
    val cornerWanted = mutableStateOf(false)

    /** The page is folding: hold the session so it is not left without a controller. */
    fun wantCorner() {
        cornerWanted.value = true
    }

    /** A video screen is opening: it has its own controller, the corner can let go. */
    fun releaseCorner() {
        cornerWanted.value = false
    }

    /**
     * The videos the corner has played, most recent last.
     *
     * "Previous" there cannot mean "the screen before this one" - the corner has no stack, that
     * is the whole point of it - so it means the video this one replaced. Only videos that the
     * corner stepped away from are on it: the first video of a session has nothing behind it and
     * says so rather than guessing.
     */
    private val cornerHistory = mutableStateListOf<Long>()

    /** How many videos "previous" can go back to. Read in composition, so it stays observable. */
    val cornerHistoryCount: Int get() = cornerHistory.size

    /** Notes the video being left behind, so "previous" can come back to it. */
    fun pushCornerVideo(videoID: Long) {
        if (cornerHistory.lastOrNull() != videoID) cornerHistory.add(videoID)
    }

    /** Takes the video behind this one, if there is one. */
    fun popCornerVideo(): Long? = cornerHistory.removeLastOrNull()

    /** The video screen is leaving on purpose, keeping the sound going. */
    fun handOff() {
        handedOff = true
    }

    /** Takes the request, clearing it: one screen leaves, one player stops being stopped. */
    fun consume(): Boolean {
        val handed = handedOff
        handedOff = false
        return handed
    }
}
