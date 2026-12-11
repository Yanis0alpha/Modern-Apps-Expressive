package com.vayunmathur.youpipe.platform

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

    /** True once this process has played something, so the small player only binds after that. */
    var hasPlayed: Boolean = false
        private set

    /** Called when a video is handed to the player: there is now something the corner can show. */
    fun markPlaying() {
        hasPlayed = true
    }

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
