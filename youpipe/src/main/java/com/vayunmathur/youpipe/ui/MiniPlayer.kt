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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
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
import com.vayunmathur.youpipe.platform.PlaybackHandoff
import com.vayunmathur.youpipe.platform.PlaybackService
import kotlinx.coroutines.delay

/**
 * How long the video screen's exit takes. The corner waits exactly this long before it builds its
 * surface, because until then the screen it replaced is still composed - and still holding the
 * session's one video surface.
 */
private const val ExitTransitionMillis = 400L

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
 *
 * It holds its controller from the moment the app starts, not from the moment it is needed. That
 * is deliberate: the video screen's controller is released as the page folds away, and the
 * session must never be left with no controller at all - that is when a media session decides it
 * is finished and lets the player go, which is exactly the frame the corner was meant to fill.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    backStack: NavBackStack<Route>,
    modifier: Modifier = Modifier,
) {
    // Only while the corner is wanted: from the fold until a video screen is opened again.
    // Holding it for the life of the process would mean a second controller attached to the
    // session through every full-screen video, which is not something the corner needs.
    if (!PlaybackHandoff.cornerWanted.value) return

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
    var playbackState by remember { mutableStateOf(Player.STATE_IDLE) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                item = mediaItem
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }
        }
        player.addListener(listener)
        item = player.currentMediaItem
        playbackState = player.playbackState
        onDispose { player.removeListener(listener) }
    }

    // Nothing loaded, the full screen already showing it, or nothing left to show: stopped and
    // finished both mean the corner would be a frozen frame. Idle is only the "stopped" case
    // here because the controller has been attached since launch - it is not a state the corner
    // sees while a video is being handed over to it.
    val videoOnScreen = backStack.backStack.any { it is Route.VideoPage }
    // The video's id rides on the media item, so tapping the corner can push the screen back on.
    val videoID = item?.mediaId?.toLongOrNull()
    if (item == null || videoOnScreen || videoID == null) return
    if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) return

    // A screen leaving keeps its composition - and its video surface - alive for the length of
    // its exit fade. A surface attached inside that window is the one the leaving screen clears
    // when it finally goes, which leaves the corner on a still frame. So the corner builds its
    // surface again once the exit is over: `key` throws the old one away and the player renders
    // into the new one, exactly as a player does when a surface is connected to it late.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(videoOnScreen) {
        if (videoOnScreen) {
            settled = false
        } else {
            delay(ExitTransitionMillis)
            settled = true
        }
    }

    Box(
        modifier = modifier
            .size(width = MiniPlayerWidth, height = MiniPlayerHeight)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .clickable { backStack.add(Route.VideoPage(videoID)) },
    ) {
        key(settled) {
            PlayerSurface(
                player = player,
                modifier = Modifier.matchParentSize(),
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
            )
        }
        IconButton(
            onClick = { player.stop() },
            modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
        ) {
            IconClose(Modifier.size(16.dp))
        }
    }
}
