package com.vayunmathur.youpipe.ui

import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

/**
 * The session's one video output, and the surfaces that may attach to it.
 *
 * media3's own `PlayerSurface` cannot carry the fold on its own. A controller's
 * `clearVideoTextureView` clears the output whatever it currently holds: it does not ask whether the
 * view it is handed is the one being rendered into. The page and the corner overlap for the whole
 * length of a fold - the leaving screen keeps composing while the arriving one attaches - so the
 * surface that goes away last takes the picture from the surface still on screen. That is both
 * symptoms at once: the poster that never lifts when a video opens, because the departing corner
 * cleared the page's surface a moment after it attached, and the black window with the sound still
 * going when it folds away, for the same reason the other way round.
 *
 * Attaching is therefore also a claim, and a surface that leaves hands the output back to the newest
 * one still composed instead of clearing it. Whoever attached last is the one the user is looking
 * at, so that is also the one allowed to let go.
 */
internal object VideoOutput {

    /** One composable's claim on the output; remembers how to attach and how to let go. */
    internal class Claim {
        internal var attach: () -> Unit = {}
        internal var release: () -> Unit = {}
        internal var live = false
    }

    /** In attachment order, so the last one is the surface drawn on top. */
    private val live = mutableListOf<Claim>()
    private var owner: Claim? = null

    /** The surface is on screen: it takes the output and paints. Called on every recomposition. */
    fun take(claim: Claim, attach: () -> Unit, release: () -> Unit) {
        claim.attach = attach
        claim.release = release
        if (!claim.live) {
            claim.live = true
            live += claim
        }
        // Only on a change of hands: these run on every recomposition, and attaching again would
        // build a new Surface from the same texture each time.
        if (owner !== claim) {
            owner = claim
            attach()
        }
    }

    /** The surface is leaving: hand the picture to whoever is still composed, if anyone is. */
    fun give(claim: Claim) {
        live -= claim
        claim.live = false
        if (owner !== claim) return
        val survivor = live.lastOrNull()
        owner = survivor
        // Re-attaching is what saves the survivor's picture from a session that has just been told
        // to forget it; it is the same call that put the first frame there.
        if (survivor != null) survivor.attach() else claim.release()
    }
}

/**
 * `player`'s picture, drawn into this composable's frame.
 *
 * Same `TextureView` the media3 composable uses - it is what lets the corner carry a rounded shape
 * and fade with the rest of the window, which a `SurfaceView` cannot do - but leaving the
 * composition no longer takes the picture away from a surface that is still showing one.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun OwnedPlayerSurface(player: Player, modifier: Modifier = Modifier) {
    val claim = remember { VideoOutput.Claim() }
    AndroidView(
        modifier = modifier,
        factory = { context -> TextureView(context) },
        update = { view ->
            VideoOutput.take(
                claim = claim,
                attach = { player.setVideoTextureView(view) },
                release = { player.clearVideoTextureView(view) },
            )
        },
        onRelease = { VideoOutput.give(claim) },
    )
}
