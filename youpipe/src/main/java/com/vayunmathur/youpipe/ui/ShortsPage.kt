package com.vayunmathur.youpipe.ui

import android.content.ComponentName
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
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
import com.vayunmathur.youpipe.platform.PlaybackService
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.loadShorts

/** The close button's touch target. */
private val ShortsCloseSize = 44.dp

/**
 * How long a short is given to produce its streams.
 *
 * Shorter than the corner's wait: a short is a small file on a page that is meant to start playing
 * as it lands, and half a minute of a still poster on a whole window is long enough to read as
 * broken.
 */
private const val ShortsStartTimeoutMs = 20_000L

/**
 * How long the page waits for the session to hand it a controller before it calls the wait failed.
 *
 * The controller is the connection to the playback service; without one nothing can be asked to
 * play, and waiting for it in silence is the same dead poster the page is trying to stop showing.
 */
private const val ShortsControllerWaitMs = 3_000L

/**
 * The vertical feed: one short per page, swiped up to the next, played in place.
 *
 * Playback is the app's own session, not a second player - the page holds a controller exactly the
 * way the corner does and hands the current video to it, so a short is a video like any other:
 * history, resume positions and the notification all see it. Only the page that is being watched
 * owns the picture; its neighbours show their own poster until they are swiped to, which is what
 * makes the feed arrive with a picture in every page rather than with a row of black rectangles.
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

    var controller by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = try {
                future.get()
            } catch (_: Exception) {
                null
            }
        }, MoreExecutors.directExecutor())
        onDispose {
            // Leaving the feed stops the short: there is no corner to inherit it here, and a video
            // still running with nothing on screen is the app talking to itself.
            controller?.stop()
            controller?.release()
            MediaController.releaseFuture(future)
        }
    }

    // What the page says when a short will not start. Silence was the bug: a poster sitting still
    // on a full window is indistinguishable from a page that never asked the session for anything,
    // so the page now says which of the two it is - and offers the one thing that can fix either.
    var attempt by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }

    val pager = rememberPagerState(pageCount = { shorts.size })
    // The video being watched is the one the session plays. Keyed on the page and the controller,
    // so a controller that arrives late still starts the short that is already on screen.
    LaunchedEffect(pager.currentPage, controller, shorts, attempt) {
        val player = controller
        if (player == null) {
            // No connection to the session yet, and no way to know from here whether one is
            // coming: give it a moment, then say so - the effect restarts the moment it arrives.
            delay(ShortsControllerWaitMs)
            if (controller == null) failed = true
            return@LaunchedEffect
        }
        val video = shorts.getOrNull(pager.currentPage) ?: return@LaunchedEffect
        failed = false
        val started = playInCorner(ypvm, player, video.videoID, timeoutMs = ShortsStartTimeoutMs)
        failed = !started
    }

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
            VerticalPager(
                state = pager,
                // One page each way is enough to have the next poster ready without holding a
                // whole feed of full-screen images in memory.
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                val video = shorts[index]
                Box(Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(video.thumbnailURL).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    controller?.let { player ->
                        if (index == pager.currentPage) {
                            OwnedPlayerSurface(player = player, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                // A scrim, not a bar: the text has to be readable over any picture
                                // without cutting a shape into the video.
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.6f),
                                )
                            )
                            .padding(horizontal = Spacing.lg, vertical = Spacing.lg)
                            // The bar floats over this page like every other, so the caption
                            // clears the band it occupies instead of running under it.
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
                        if (failed) {
                            // A tap, not a message: the same short, asked for again. If it fails
                            // twice the video is the problem and not the attempt, but the page
                            // has given the viewer the one move that costs nothing.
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
