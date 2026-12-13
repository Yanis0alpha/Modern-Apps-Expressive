package com.vayunmathur.youpipe.ui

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.IconNavigation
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
 * The page used to be a bare list row, a full-bleed subscribe bar and a hairline - a form with a
 * feed under it. It is two things now: a [ChannelHeader] card and, past a [WavyDivider], the
 * channel's videos under a quiet label. The card and the rule live in one lazy item, so the
 * channel's identity scrolls away with the videos instead of holding a band of the window forever,
 * which is the other half of what made it look like a settings page.
 *
 * The same items serve the compact list and the expanded grid - the grid just spans them across
 * its columns - so the two layouts cannot drift apart.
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
                    )
                }
                items(videos, key = { it.videoID }) {
                    VideoItem(backStack, youPipeViewModel, it, false, vertical = true)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = paddingValues,
            ) {
                item(key = "channel-intro") {
                    ChannelIntro(
                        channelInfo = channelInfo,
                        subscribed = existingSubscription != null,
                        onToggleSubscription = onToggleSubscription,
                        hasVideos = videos.isNotEmpty(),
                    )
                }
                items(videos, key = { it.videoID }) {
                    VideoItem(backStack, youPipeViewModel, it, false)
                }
            }
        }
    }
}

/**
 * The top of the page: who the channel is, the rule under it, and what the list below is.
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
) {
    Column {
        if (channelInfo != null) {
            ChannelHeader(
                channelInfo = channelInfo,
                subscribed = subscribed,
                onToggleSubscription = onToggleSubscription,
                modifier = Modifier.padding(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.md,
                ),
            )
            // The same rule the saved page uses: two groups of one page, told apart quietly.
            WavyDivider(
                Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            )
        }
        if (hasVideos) {
            Text(
                stringResource(R.string.label_videos),
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = if (channelInfo == null) Spacing.md else 0.dp,
                    bottom = Spacing.xs,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
