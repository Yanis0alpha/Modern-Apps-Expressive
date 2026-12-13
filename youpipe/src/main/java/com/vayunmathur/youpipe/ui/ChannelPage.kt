package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.IconNavigation
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.data.Subscription
import com.vayunmathur.youpipe.network.decodeHtml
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

/** How wide a column of tiles may get before a wide window takes another one. */
private val WideColumnWidth = 320.dp

/**
 * One channel: the card that says who it is, and the videos it has.
 *
 * The videos are tiles, not rows: two columns of them on a phone, one connected stack per column,
 * wearing the same corners as a stack of groups or folders. A channel is a set of videos rather
 * than a feed of them - there is nothing to watch, only things to pick - and a pair of connected
 * columns says that in a way a list of identical rows does not. Each column rounds off at its own
 * ends, so the pair reads as two groups standing side by side, not as a grid.
 *
 * The card and the rule above them live in one lazy item, spanned across the columns, so the
 * channel's identity scrolls away with the videos instead of holding a band of the window.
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
        title = {},
        navigationIcon = { IconNavigation(backStack) },
    ) { paddingValues ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Two groups on a phone - left and right - and as many as a wide window holds at the
            // width one tile needs. Both cases are one code path, so they cannot drift apart.
            val columns = if (isExpandedWidth()) {
                maxOf(2, (maxWidth / WideColumnWidth).toInt())
            } else {
                2
            }
            val direction = LocalLayoutDirection.current
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = paddingValues.calculateStartPadding(direction) + Spacing.md,
                    end = paddingValues.calculateEndPadding(direction) + Spacing.md,
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + Spacing.xl,
                ),
                // A gap inside a column, and the same gap between the columns: wide enough to
                // part two stacks, narrow enough that each still reads as one thing.
                verticalArrangement = Arrangement.spacedBy(StackedTileGap),
                horizontalArrangement = Arrangement.spacedBy(StackedTileGap),
            ) {
                item(key = "channel-intro", span = { GridItemSpan(maxLineSpan) }) {
                    ChannelIntro(
                        channelInfo = channelInfo,
                        subscribed = existingSubscription != null,
                        onToggleSubscription = onToggleSubscription,
                        hasVideos = videos.isNotEmpty(),
                    )
                }
                itemsIndexed(videos, key = { _, video -> video.videoID }) { index, video ->
                    val column = index % columns
                    val rows = columnRows(videos.size, column, columns)
                    ChannelVideoTile(
                        video = video,
                        shape = stackedTileShape(index / columns, rows),
                        onClick = { backStack.add(Route.VideoPage(video.videoID)) },
                    )
                }
            }
        }
    }
}

/**
 * How many tiles the column holding tile [column] of a grid of [columns] has, so the last one in
 * that column can round off: with an odd number of videos the left column is the longer one.
 */
private fun columnRows(count: Int, column: Int, columns: Int): Int =
    (count + columns - 1 - column) / columns

/** One video as a segment of its column: the title, and the two numbers that place it. */
@Composable
private fun ChannelVideoTile(
    video: VideoInfo,
    shape: Shape,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    StackedTile(
        title = video.name.decodeHtml(),
        supporting = stringResource(
            R.string.video_stat_format,
            countString(context, video.views),
            uploadTimeAgo(context, video.uploadDate),
        ),
        shape = shape,
        onClick = onClick,
    )
}

/**
 * The top of the page: who the channel is, the rule under it, and what the tiles below are.
 *
 * One item rather than three, because they are one thing - the page's introduction - and a list
 * that scrolls its own heading away a piece at a time looks broken half-way through the gesture.
 * It carries no side padding of its own: the grid that holds it already has the page's margins.
 */
@Composable
private fun ChannelIntro(
    channelInfo: ChannelInfo?,
    subscribed: Boolean,
    onToggleSubscription: () -> Unit,
    hasVideos: Boolean,
) {
    Column {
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
