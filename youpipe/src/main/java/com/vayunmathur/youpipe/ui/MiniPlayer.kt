package com.vayunmathur.youpipe.ui

import android.content.ComponentName
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.google.common.util.concurrent.MoreExecutors
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.PlaybackService

/** How big the small player is: a 16:9 window, small enough to sit in the corner unasked. */
private val MiniPlayerWidth = 168.dp
private val MiniPlayerHeight = 94.dp

/**
 * The video, shrunk into the corner and still playing.
 *
 * It reads the session rather than the page: the page is gone by the time this is on screen, and
 * the sound is coming out of [PlaybackService], so a second controller on the same session is all
 * this needs. That also means it survives a tab switch, a channel page, a search - anywhere the
 * video screen is not.
 *
 * Tapping it re-opens the video; the cross beside it stops playback and takes it away.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    backStack: NavBackStack<Route>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            // Cancellation during navigation is expected; a real failure just means no corner.
            controller = try {
                future.get()
            } catch (_: Exception) {
                null
            }
        }, MoreExecutors.directExecutor())
        onDispose {
            controller?.release()
            MediaController.releaseFuture(future)
        }
    }

    val player = controller ?: return
    var item by remember { mutableStateOf<MediaItem?>(null) }
    var idle by remember { mutableStateOf(true) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                item = mediaItem
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                idle = playbackState == Player.STATE_IDLE
            }
        }
        player.addListener(listener)
        item = player.currentMediaItem
        idle = player.playbackState == Player.STATE_IDLE
        onDispose { player.removeListener(listener) }
    }

    // The video's id rides on the media item, so tapping the corner can push the screen back on.
    val videoID = item?.mediaId?.toLongOrNull()
    if (item == null || idle || videoID == null) return

    Box(
        modifier = modifier
            .size(width = MiniPlayerWidth, height = MiniPlayerHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .clickable { backStack.add(Route.VideoPage(videoID)) },
    ) {
        PlayerSurface(
            player = player,
            modifier = Modifier.matchParentSize(),
            surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
        )
        IconButton(
            onClick = { player.stop() },
            modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
        ) {
            IconClose(Modifier.size(16.dp))
        }
    }
}
