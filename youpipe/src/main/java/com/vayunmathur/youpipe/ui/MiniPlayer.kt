package com.vayunmathur.youpipe.ui

import android.content.ComponentName
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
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
import kotlinx.coroutines.launch

/**
 * How long the video screen's exit takes. The corner waits exactly this long before it builds its
 * surface, because until then the screen it replaced is still composed - and still holding the
 * session's one video surface.
 */
private const val ExitTransitionMillis = 400L

/**
 * The corner's long edge. The short one follows the video: a landscape video gets a wide, short
 * window and a vertical one gets a tall, narrow one, so the picture is never letterboxed into a
 * shape that has nothing to do with it.
 */
private val MiniPlayerMaxSide = 168.dp

/** How far down the corner has to be dragged before letting go closes it. */
private val MiniPlayerDismissDistance = 56.dp

/** 16:9, until the player says otherwise. */
private const val DefaultAspectRatio = 16f / 9f

/**
 * The video, shrunk into the corner and still playing.
 *
 * It reads the session rather than the page: the page is gone by the time this is on screen, and
 * the sound is coming out of [PlaybackService], so a second controller on the same session is all
 * this needs. That also means it survives a tab switch, a channel page, a search - anywhere the
 * video screen is not.
 *
 * Tapping it re-opens the video. Dragging it down and letting go past
 * [MiniPlayerDismissDistance] closes it, and so does the cross in its corner.
 *
 * It holds its controller from the first frame of the fold until a video screen is opened again,
 * and not for the life of the process: the session must never be left with no controller at all
 * while it is being handed over - that is when it decides it is finished and lets the player go -
 * but it does not need a second one while a full-screen video is playing.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    backStack: NavBackStack<Route>,
    modifier: Modifier = Modifier,
) {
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
    var aspectRatio by remember { mutableStateOf(DefaultAspectRatio) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                item = mediaItem
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatio = videoSize.width.toFloat() / videoSize.height *
                        videoSize.pixelWidthHeightRatio
                }
            }
        }
        player.addListener(listener)
        item = player.currentMediaItem
        playbackState = player.playbackState
        // The corner is usually built on a video that has already drawn a frame, so the listener
        // above may never be told the size of it.
        val size = player.videoSize
        if (size.width > 0 && size.height > 0) {
            aspectRatio = size.width.toFloat() / size.height * size.pixelWidthHeightRatio
        }
        onDispose { player.removeListener(listener) }
    }

    // Nothing loaded, the full screen already showing it, or nothing left to show: stopped and
    // finished both mean the corner would be a frozen frame.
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

    // Square to 2.4:1 either way: a vertical video gets a narrow, tall window rather than being
    // squeezed into a wide one, and a very tall one cannot grow past the corner.
    val aspect = aspectRatio.coerceIn(0.4f, 2.4f)
    val width = if (aspect >= 1f) MiniPlayerMaxSide else MiniPlayerMaxSide * aspect
    val height = if (aspect >= 1f) MiniPlayerMaxSide / aspect else MiniPlayerMaxSide

    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dismissAt = with(LocalDensity.current) { MiniPlayerDismissDistance.toPx() }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer { translationY = drag.value }
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .pointerInput(videoID) {
                detectTapGestures { backStack.add(Route.VideoPage(videoID)) }
            }
            .pointerInput(videoID) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag.value > dismissAt) {
                            player.stop()
                        } else {
                            scope.launch { drag.animateTo(0f) }
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            drag.snapTo((drag.value + dragAmount).coerceAtLeast(0f))
                        }
                    },
                )
            },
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
