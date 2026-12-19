package com.vayunmathur.youpipe.ui

import android.content.ComponentName
import androidx.annotation.OptIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import androidx.compose.ui.layout.ContentScale
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.PlaybackHandoff
import com.vayunmathur.youpipe.platform.PlaybackService
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How long the video screen's exit takes. The corner waits exactly this long before it builds its
 * surface, because until then the screen it replaced is still composed - and still holding the
 * session's one video surface.
 */
private const val ExitTransitionMillis = 200L

/** The longest a poster may stand in for a picture that has not arrived. */
internal const val PosterTimeoutMillis = 1_500L

/**
 * The window's own corner and edge. A small window that is a crop of another screen reads as a
 * preview; a hairline and a little more rounding make it read as a window sitting on the page.
 */
private val MiniPlayerCorner = 16.dp
private val MiniPlayerBorder = 1.dp
private const val MiniPlayerBorderAlpha = 0.16f

/**
 * The corner's long edge at rest. The short one follows the video: a landscape video gets a wide,
 * short window and a vertical one gets a tall, narrow one, so the picture is never letterboxed into
 * a shape that has nothing to do with it.
 */
internal val MiniPlayerSide = 168.dp

/** How far the window rests above the bottom edge, above the bar's band. */
private val MiniPlayerBaseClearance =
    BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.lg

/** 16:9, until the player says otherwise. */
private const val DefaultAspectRatio = 16f / 9f

/**
 * The video, shrunk into a floating window over every page and still playing.
 *
 * It reads the session rather than the page: the page is gone by the time this is on screen, and
 * the sound is coming out of [PlaybackService], so a second controller on the same session is all
 * this needs. That also means it survives a tab switch, a channel page, a search - anywhere the
 * video screen is not.
 *
 * It is dragged sideways to either edge and settles on whichever one it was let go nearer to, and
 * on the right it rides above the search button rather than covering it. Dragging it down closes
 * it, and so does the cross in its corner. A tap does not open the video any more: it shows the
 * controls, because opening a video from here is what the controls are for and every other tap
 * would mean leaving the page being browsed.
 *
 * Holding a corner of it and dragging resizes it, the way a window is resized: the picture keeps
 * its shape, and the next video starts at the default size again.
 */
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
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
    var isPlaying by remember { mutableStateOf(false) }
    // Whether the window has a picture in it yet. Until it does, the video's poster stands in -
    // see below: black there is the fold ending in a hole.
    var rendered by remember { mutableStateOf(false) }
    var aspectRatio by remember { mutableStateOf(DefaultAspectRatio) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                item = mediaItem
                // The picture was for the video that has just been replaced: the new one has not
                // drawn anything yet.
                rendered = false
            }

            override fun onRenderedFirstFrame() {
                rendered = true
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspectRatio = videoSize.width.toFloat() / videoSize.height *
                        videoSize.pixelWidthHeightRatio
                }
            }
        }
        player.addListener(listener)
        // Whatever made the session audio-only - picture-in-picture, the task being removed while it
        // played - left the video track switched off, and such a player runs its clock and its sound
        // while drawing nothing at all. The page switches it back on when a video is opened; a video
        // can also arrive here without a page being opened, so the corner does the same, or it
        // inherits a black window with the sound going.
        if (C.TRACK_TYPE_VIDEO in player.trackSelectionParameters.disabledTrackTypes) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .build()
        }
        item = player.currentMediaItem
        playbackState = player.playbackState
        isPlaying = player.isPlaying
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
    // The video's id rides on the media item, so the corner knows which video it is playing.
    val videoID = item?.mediaId?.toLongOrNull()
    if (item == null || videoOnScreen || videoID == null) return
    if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) return

    // A screen leaving keeps its composition - and its video surface - alive for the length of
    // its exit fade. A surface attached inside that window is the one the leaving screen clears
    // when it finally goes, which leaves the corner on a still frame. So the corner builds its
    // surface again once the exit is over: `key` throws the old one away and the player renders
    // into the new one, exactly as a player does when a surface is connected to it late.
    var settled by remember { mutableStateOf(false) }
    // The picture starts over with every surface. A live player paints within a moment, so a
    // poster still up after this long is a surface that never arrived - and a frozen poster is
    // worse than a black window, so the wait is not left to hang.
    LaunchedEffect(settled) {
        rendered = false
        delay(PosterTimeoutMillis)
        rendered = true
    }
    LaunchedEffect(videoOnScreen) {
        if (videoOnScreen) {
            settled = false
        } else {
            delay(ExitTransitionMillis)
            settled = true
        }
    }

    // Square to 2.4:1 either way: a vertical video gets a narrow, tall window rather than being
    // squeezed into a wide one, and a very tall one cannot grow past the corner. The pinch only
    // scales the long edge, and starts over with every video.
    val aspect = aspectRatio.coerceIn(0.4f, 2.4f)
    val sizeScaleState = remember(videoID) { mutableStateOf(1f) }
    val sizeScale by sizeScaleState
    val side = (MiniPlayerSide * sizeScale).coerceIn(MiniPlayerMinSide, MiniPlayerMaxSide)
    val width = if (aspect >= 1f) side else side * aspect
    val height = if (aspect >= 1f) side / aspect else side

    val density = LocalDensity.current
    val widthPx = with(density) { width.toPx() }
    val marginPx = with(density) { Spacing.lg.toPx() }
    // How far it can travel: the window is placed one margin in from the left, so the far side is
    // the width less both margins.
    val containerWidthPx = LocalWindowInfo.current.containerSize.width.toFloat()
    val containerHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val maxX = (containerWidthPx - widthPx - 2 * marginPx).coerceAtLeast(0f)
    // Free to be carried anywhere: it rests one clearance above the bottom edge, so the most it
    // can climb is that clearance plus a margin less than the whole window.
    val heightPx = with(density) { height.toPx() }
    val baseClearancePx = with(density) { MiniPlayerBaseClearance.toPx() }
    val minY = -(containerHeightPx - heightPx - baseClearancePx - marginPx).coerceAtMost(0f)

    val offsetX = remember { Animatable(0f) }
    val liftY = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val onRightState = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val widthPxState = rememberUpdatedState(widthPx)
    val maxXState = rememberUpdatedState(maxX)
    val minYState = rememberUpdatedState(minY)

    // A wider window cannot stay further right than the edge allows.
    LaunchedEffect(maxX) {
        if (offsetX.value > maxX) offsetX.snapTo(maxX)
    }

    val videoState by ypvm.videoState.collectAsState()
    val related = videoState.relatedVideos
    val canGoNext = videoState.videoID == videoID && related.isNotEmpty()
    val canGoPrevious = PlaybackHandoff.cornerHistoryCount > 0

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                translationX = offsetX.value
                translationY = liftY.value + dragY.value
            }
            .clip(RoundedCornerShape(MiniPlayerCorner))
            .background(Color.Black)
            .border(MiniPlayerBorder, Color.White.copy(alpha = MiniPlayerBorderAlpha), RoundedCornerShape(MiniPlayerCorner))
            // One gesture for the three things a finger can mean here; see cornerGestures.
            .cornerGestures(
                gestureKey = videoID,
                offsetX = offsetX,
                liftY = liftY,
                dragY = dragY,
                sizeScale = sizeScaleState,
                onRight = onRightState,
                widthPx = widthPxState,
                maxX = maxXState,
                minY = minYState,
                scope = scope,
                // A tap on the picture is play or pause, everywhere else it is: the controls are
                // already on the window, so there is nothing to reveal.
                onTap = {
                    if (player.isPlaying) player.pause() else player.play()
                },
                onClose = { player.stop() },
                // Pulled up, the video opens again - into the page's fold, which starts folded
                // into the corner. The corner it has to start from is the one the window was let
                // go at, not the one it would have rested at: without that, a window carried up
                // would open from somewhere else and the pull would end in a jump.
                onOpen = {
                    VideoPageReveal.openLiftX = offsetX.value
                    VideoPageReveal.openLiftY = liftY.value + dragY.value
                    backStack.add(Route.VideoPage(videoID))
                },
            )
    ) {
        key(settled) {
            OwnedPlayerSurface(player = player, modifier = Modifier.matchParentSize())
        }
        // A surface cannot be attached to two screens at once, so for the first moments after the
        // fold the picture is not live yet. A black window there is the hole the fold used to end
        // in; the video's own poster is what was on that screen a second ago, so it is what the
        // corner holds until the picture takes over.
        val posterAlpha by animateFloatAsState(
            targetValue = if (rendered) 0f else 1f,
            animationSpec = tween(180),
        )
        if (posterAlpha > 0.01f) {
            val poster = if (videoState.videoID == videoID) videoState.data?.thumbnailURL else null
            if (poster != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(poster).build(),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize()
                        .graphicsLayer { alpha = posterAlpha },
                    contentScale = ContentScale.Crop,
                )
            }
        }
        MiniPlayerControls(
            playing = isPlaying,
            canGoPrevious = canGoPrevious,
            canGoNext = canGoNext,
            onPrevious = {
                PlaybackHandoff.popCornerVideo()?.let { previous ->
                    PlaybackHandoff.pushCornerVideo(videoID)
                    scope.launch { playInCorner(ypvm, player, previous) }
                }
            },
            onPlayPause = {
                if (player.isPlaying) player.pause() else player.play()
            },
            onNext = {
                // The same rule the television remote uses: forward is the first related
                // video, and there is no forward when there is none.
                related.firstOrNull()?.let { next ->
                    PlaybackHandoff.pushCornerVideo(videoID)
                    scope.launch { playInCorner(ypvm, player, next.videoID) }
                }
            },
            onClose = { player.stop() },
            modifier = Modifier.matchParentSize(),
        )
    }
}
