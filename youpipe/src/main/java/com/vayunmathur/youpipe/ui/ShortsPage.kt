package com.vayunmathur.youpipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.LocalBottomBarClearance
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.loadShorts
import com.vayunmathur.youpipe.platform.loadVideo

/** The close button's touch target. */
private val ShortsCloseSize = 44.dp

/**
 * The vertical feed: one short per page, swiped up to the next, played in place.
 *
 * Playback is the video screen's, not a second one built here: the page asks for the current
 * short's streams exactly the way a video page does, and hands them to
 * [rememberVideoPlayerPlaybackState] - the same controller, the same stream pick (the tallest at
 * or below the device, never 4K on a 720p phone), the same resume point, the same subtitle and
 * sponsor handling. An earlier version of this page built its own media item out of the corner's
 * helper and never played a frame; the player is not something to have two of.
 *
 * Only the page being watched owns the picture. Its neighbours show their own poster until they are
 * swiped to, which is what makes the feed arrive with a picture in every page rather than with a
 * row of black rectangles - and the player itself is drawn behind the pager, so the caption of the
 * current short sits on the video instead of on an opaque page.
 *
 * The pager is vertical on purpose. A horizontal one would fight the window's own back gesture on
 * the edge, and the shape of the content - tall videos, one after another - is what a thumb expects
 * to move up and down.
 */
@Composable
internal fun ShortsPage(backStack: NavBackStack<Route>, ypvm: YouPipeViewModel) {
    val context = LocalContext.current
    // The page's own list, not the home feed's: see [loadShorts] - recommendations can, by the
    // viewer's own settings, hold no short videos at all, which is not something a shorts page can
    // be built out of.
    val shorts by ypvm.shorts.collectAsState()
    val loading by ypvm.shortsLoading.collectAsState()
    // Asked for once per visit: an empty list is asked again every time the page opens (a first
    // run, or a load that failed while offline), and a list already in hand is not fetched again
    // for every switch to this tab.
    LaunchedEffect(Unit) {
        if (ypvm.shorts.value.isEmpty() && !ypvm.shortsLoading.value) ypvm.loadShorts()
    }

    val videoState by ypvm.videoState.collectAsState()
    val pager = rememberPagerState(pageCount = { shorts.size })
    val current = shorts.getOrNull(pager.currentPage)

    // The one thing this page asks of the extractor: the streams of the short it is showing. A
    // retry asks again - the browser has moved, or the request simply failed.
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(current?.videoID, attempt) {
        val video = current ?: return@LaunchedEffect
        ypvm.loadVideo(video.videoID, downloadedVideo = null)
    }

    // Ready means these streams belong to this short: loadVideo clears the state first, so a page
    // that has just been swiped to is never shown the streams of the one before it.
    val ready = current != null &&
        videoState.videoID == current.videoID &&
        videoState.videoStreams.isNotEmpty()
    // Nothing to draw and nothing coming: the extractor said so. That is worth a line and a tap;
    // a still poster on a full window says neither.
    val failed = current != null && videoState.videoID == current.videoID && videoState.error
    // Whether the picture has actually arrived. Until it has, the poster stays: dropping it the
    // moment the streams are known would put a black frame between the thumbnail and the video,
    // and on a full window that reads as a flash. Keyed on the short, so every page starts over.
    var rendered by remember(current?.videoID) { mutableStateOf(false) }

    // A tab, so the stack under this page is just this page and the system would leave the app
    // on Back. Leaving the feed is not leaving the app: back goes Home, and only a second press
    // at Home closes anything.
    BackHandler { backStack.reset(Route.Home) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (shorts.isEmpty()) {
            Text(
                text = stringResource(if (loading) R.string.shorts_loading else R.string.shorts_empty),
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            // Behind the pager, so the page above it can stay transparent and carry only the
            // caption: the feed's picture and its words are one frame, not two.
            if (current != null && ready) {
                ShortsPicture(ypvm, current, videoState, onRendered = { rendered = true })
            }
            VerticalPager(
                state = pager,
                // One page each way is enough to have the next poster ready without holding a
                // whole feed of full-screen images in memory.
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                val video = shorts[index]
                val isCurrent = video.videoID == current?.videoID
                Box(Modifier.fillMaxSize()) {
                    // The page being watched leaves the window to the player behind it; every
                    // other page - and this one until its streams arrive - shows its poster.
                    if (!isCurrent || !ready || !rendered) {
                        // Fitted, not cropped: a thumbnail is 16:9 and the window is not, so
                        // filling it means magnifying the middle of the frame - which is the
                        // "everything is zoomed" the page used to open on. The bars look like a
                        // picture that has not started yet, which is exactly what they are.
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(video.thumbnailURL).build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                // A scrim, not a bar: the text has to be readable over any picture
                                // without cutting a shape into the video.
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.6f),
                                )
                            )
                            // The bar is not drawn over this page - the feed has the whole
                            // window - so the caption sits on the bottom edge instead of floating
                            // above a band that would hold nothing. The clearance is what the
                            // navigation publishes, which is zero here by design.
                            .padding(horizontal = Spacing.lg, vertical = Spacing.lg)
                            .padding(bottom = LocalBottomBarClearance.current),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(text = video.name, color = Color.White, fontSize = 15.sp, maxLines = 2)
                        Text(
                            text = video.author,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                        if (isCurrent && failed) {
                            // A tap, not a message: the same short, asked for again.
                            Surface(
                                onClick = { attempt++ },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = stringResource(R.string.shorts_failed),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(
                                        horizontal = Spacing.md,
                                        vertical = Spacing.sm,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Out of the feed, from anywhere in it. This page is a tab, so leaving is a reset rather
        // than a pop: a pop would empty the stack and leave the window with nothing to draw.
        Surface(
            onClick = { backStack.reset(Route.Home) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(Spacing.lg)
                .size(ShortsCloseSize),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.45f),
            shadowElevation = 0.dp,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IconClose(tint = Color.White)
            }
        }
    }
}

/**
 * The picture of the current short, with the video screen's own playback behind it.
 *
 * The controller, the stream pick and the media item are [rememberVideoPlayerPlaybackState]'s: the
 * feed has no second way of starting a video, because a second way is a second set of bugs. What
 * is left here is the surface - and only the current page composes one, so the session is never
 * asked to paint into two windows at once.
 */
@Composable
private fun ShortsPicture(
    ypvm: YouPipeViewModel,
    video: VideoInfo,
    state: YouPipeViewModel.VideoState,
    onRendered: () -> Unit,
) {
    val playback = rememberVideoPlayerPlaybackState(
        ypvm = ypvm,
        videoInfo = video,
        videoStreams = state.videoStreams,
        audioStreams = state.audioStreams,
        subtitles = state.subtitles,
    )
    val controller = playback.controller
    DisposableEffect(controller) {
        if (controller == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                onRendered()
            }
        }
        controller.addListener(listener)
        // A controller that connects onto a video already showing a picture is never told about
        // the frame it missed, so the player is asked instead of waited on.
        if (controller.videoSize.height > 0) onRendered()
        onDispose { controller.removeListener(listener) }
    }
    // The surface takes the picture's own shape, never the window's: a texture view stretches
    // whatever it is given to fill its bounds, so a landscape short in a portrait window came out
    // magnified and cut down both sides - and the next short, being vertical, looked right. Sized
    // by the reported aspect ratio, every short is drawn whole, with bars where it is shorter than
    // the window.
    val aspect = playback.aspectRatio
    controller?.let { player ->
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Which edge the picture is limited by is the window's business, not a fixed 16:9:
            // the surface takes the whole width when the video is wider than the window and the
            // whole height when it is taller, and the other edge follows the video's shape.
            val windowAspect = maxWidth / maxHeight
            OwnedPlayerSurface(
                player = player,
                modifier = if (aspect >= windowAspect) {
                    Modifier.fillMaxWidth().aspectRatio(aspect)
                } else {
                    Modifier.fillMaxHeight().aspectRatio(aspect)
                },
            )
        }
    }
}
