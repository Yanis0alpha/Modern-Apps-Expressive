package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.adaptiveGridCells
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.data.Subscription
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Contract for item info. */
interface ItemInfo
/** Immutable value describing channel info; carries name, channelID, subscribers, videos, avatar. */
@Serializable
data class ChannelInfo(val name: String, val channelID: String, val subscribers: Long, val videos: Int, val avatar: String): ItemInfo {
    fun toSubscription(): Subscription {
        return Subscription(name = name, channelID = channelID, avatarURL = avatar)
    }
}

/** Immutable value describing video info; carries name, videoID, duration, views, uploadDate, thumbnailURL, author, isPaid. */
@Serializable
data class VideoInfo(val name: String, val videoID: Long, val duration: Long, val views: Long, val uploadDate: Instant, val thumbnailURL: String, val author: String, val isPaid: Boolean = false): ItemInfo

/**
 * One channel: the card that says who it is, and the videos it has.
 *
 * A video is two tiles, not one: the capture on the left, the title and its numbers on the right,
 * kept 2 dp apart so they are separated without being
 * detached, the pair rounded on its outside and only softened where it faces itself. That is the
 * feed's card, and a channel's videos should be the same object as everywhere else in the app - a
 * channel is not a second way of drawing a video.
 *
 * The card, the rule and the label above them live in one lazy item, so the channel's identity
 * scrolls away with the videos instead of holding a band of the window. On a wide window the
 * videos take the stacked grid cell instead: one column of split cards would stretch the capture
 * to the width of the window.
 */
@Composable
fun ChannelPage(
    backStack: NavBackStack<Route>,
    youPipeViewModel: YouPipeViewModel,
    channelID: String,
) {
    val channelState by youPipeViewModel.channelState.collectAsState()
    val videos = channelState.videos
    val channelInfo = channelState.info

    val subscriptions by youPipeViewModel.subscriptions.collectAsState()

    LaunchedEffect(channelID) {
        youPipeViewModel.loadChannel(channelID)
    }

    val existingSubscription = channelInfo?.let { info ->
        subscriptions.firstOrNull { it.channelID == info.channelID }
    }
    val onToggleSubscription: () -> Unit = {
        if (channelInfo != null) {
            if (existingSubscription == null) {
                youPipeViewModel.upsertSubscription(channelInfo.toSubscription())
            } else {
                youPipeViewModel.deleteSubscription(existingSubscription)
            }
        }
    }

    AppScaffold(
        // No band: the way back floats over the page it leaves.
        topBar = { TopPillBar(start = { BackPill(backStack) }) },
    ) { paddingValues ->
        if (isExpandedWidth()) {
            LazyVerticalGrid(
                columns = adaptiveGridCells(320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = paddingValues,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item(key = "channel-intro", span = { GridItemSpan(maxLineSpan) }) {
                    ChannelIntro(
                        channelInfo = channelInfo,
                        subscribed = existingSubscription != null,
                        onToggleSubscription = onToggleSubscription,
                        hasVideos = videos.isNotEmpty(),
                        modifier = Modifier.padding(horizontal = Spacing.md),
                    )
                }
                items(videos, key = { it.videoID }) { video ->
                    VideoItem(backStack, youPipeViewModel, video, false, vertical = true)
                }
            }
        } else {
            val context = LocalContext.current
            LazyColumn(
                // The page's own ground behind the cards, so the silhouette, the seam and the
                // corners stay legible in either brightness - the feed draws itself the same way.
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = paddingValues,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                item(key = "channel-intro") {
                    ChannelIntro(
                        channelInfo = channelInfo,
                        subscribed = existingSubscription != null,
                        onToggleSubscription = onToggleSubscription,
                        hasVideos = videos.isNotEmpty(),
                        modifier = Modifier.padding(horizontal = Spacing.md),
                    )
                }
                items(videos, key = { it.videoID }) { video ->
                    VideoFeedCard(
                        row = videoRowState(context, video, showAuthor = false),
                        openVideo = { backStack.add(Route.VideoPage(it)) },
                        // The morph into the player's title, keyed once: this page is the origin
                        // of every title it opens.
                        titleSharedKey = "youpipe-video-title-${video.videoID}",
                        modifier = Modifier.padding(horizontal = Spacing.md),
                    )
                }
            }
        }
    }
}

/**
 * The top of the page: who the channel is, the rule under it, and what the cards below are.
 *
 * One item rather than three, because they are one thing - the page's introduction - and a list
 * that scrolls its own heading away a piece at a time looks broken half-way through the gesture.
 */
@Composable
private fun ChannelIntro(
    channelInfo: ChannelInfo?,
    subscribed: Boolean,
    onToggleSubscription: () -> Unit,
    hasVideos: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (channelInfo != null) {
            ChannelHeader(
                channelInfo = channelInfo,
                subscribed = subscribed,
                onToggleSubscription = onToggleSubscription,
                modifier = Modifier.padding(top = Spacing.md),
            )
            // The same rule the saved page uses: two groups of one page, told apart quietly.
            WavyDivider(
                Modifier.padding(vertical = Spacing.md),
            )
        }
        if (hasVideos) {
            Text(
                stringResource(R.string.label_videos),
                modifier = Modifier.padding(
                    top = if (channelInfo == null) Spacing.md else 0.dp,
                    bottom = Spacing.xs,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
