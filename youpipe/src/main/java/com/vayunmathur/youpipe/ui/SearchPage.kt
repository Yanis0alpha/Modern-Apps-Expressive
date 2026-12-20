package com.vayunmathur.youpipe.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconArrowUpward
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Surface
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.vayunmathur.library.ui.FloatingActionButton
import com.vayunmathur.library.ui.IconPlay
import com.vayunmathur.library.ui.IconSearch
import com.vayunmathur.library.ui.Spacing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.SearchActions
import com.vayunmathur.youpipe.platform.SearchResultRow
import com.vayunmathur.youpipe.platform.SearchUiState
import com.vayunmathur.youpipe.platform.VideoRowState
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.resolveWatchUrl
import com.vayunmathur.youpipe.platform.blockChannel
import com.vayunmathur.youpipe.platform.boostChannel
import com.vayunmathur.youpipe.platform.loadRecommendations
import com.vayunmathur.youpipe.platform.pinChannel
import com.vayunmathur.youpipe.platform.removeInterest

/**
 * Home: the recommendation feed, with search living in the top app bar.
 *
 * Binder only — it turns the ViewModel's flows into a [SearchUiState] and hands that to
 * [SearchScreen], which is what the store listing preview renders.
 */
@Composable
fun SearchPage(
    backStack: NavBackStack<Route>,
    youPipeViewModel: YouPipeViewModel,
) {
    val searchQuery by youPipeViewModel.searchQuery.collectAsState()
    val suggestions by youPipeViewModel.suggestions.collectAsState()
    val searchResults by youPipeViewModel.searchResults.collectAsState()
    val recommendations by youPipeViewModel.recommendations.collectAsState()
    val recommendationsLoading by youPipeViewModel.recommendationsLoading.collectAsState()

    // Resume bars used to come from a per-row flow. One flow over the whole history table
    // gets the same numbers while letting a row stay a plain value.
    val history by youPipeViewModel.historyVideos.collectAsState()
    val deArrowEnabled by youPipeViewModel.deArrowEnabled.collectAsState()
    val deArrowCache by youPipeViewModel.deArrowCache.collectAsState()
    val progressById = remember(history) { history.associate { it.id to it.progress } }
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        youPipeViewModel.loadRecommendations()
    }

    fun rowFor(video: VideoInfo, reason: String? = null): VideoRowState {
        val deArrow = if (deArrowEnabled) deArrowCache[video.videoID] else null
        val watched = progressById[video.videoID] ?: 0L
        return videoRowState(
            context = context,
            videoInfo = video,
            showAuthor = true,
            reason = reason,
            percentWatched = watchedPercent(watched, video.duration),
            deArrowTitle = deArrow?.title,
            deArrowThumbnailURL = deArrow?.thumbnailUrl,
        )
    }

    val state = SearchUiState(
        query = searchQuery,
        suggestions = suggestions,
        results = searchResults.mapNotNull { item ->
            when (item) {
                is VideoInfo -> SearchResultRow.Video(rowFor(item))
                is ChannelInfo -> SearchResultRow.Channel(
                    channelID = item.channelID,
                    name = item.name,
                    avatarURL = item.avatar,
                    subscribers = resources.getString(
                        R.string.subscribers_count,
                        countString(context, item.subscribers),
                    ),
                )
                else -> null
            }
        },
        recommendations = recommendations.map { rowFor(it.video, it.reason) },
        recommendationsLoading = recommendationsLoading,
    )

    val actions: SearchActions = object : SearchActions {
        override fun setSearchQuery(query: String) = youPipeViewModel.setSearchQuery(query)

        override fun refresh() = youPipeViewModel.loadRecommendations()

        override fun submitSearch(): Boolean {
            val watchID = youPipeViewModel.resolveWatchUrl()
            if (watchID == null) {
                youPipeViewModel.performSearch()
                return false
            }
            backStack.add(Route.VideoPage(watchID))
            return true
        }

        override fun openVideo(videoID: Long) {
            backStack.add(Route.VideoPage(videoID))
        }

        override fun openChannel(channelID: String) {
            backStack.add(Route.ChannelPage(channelID))
        }

        override fun notInterested(channelKey: String) =
            youPipeViewModel.removeInterest(channelKey = channelKey)

        override fun moreLikeThis(channelKey: String) = youPipeViewModel.boostChannel(channelKey)

        override fun pinChannel(channelKey: String) = youPipeViewModel.pinChannel(channelKey)

        override fun blockChannel(channelKey: String) = youPipeViewModel.blockChannel(channelKey)
    }

    // The search sheet's entry point. Drawn over the feed rather than in a scaffold slot, so
    // the feed keeps scrolling behind both it and the navigation bar.
    var searchSheetOpen by remember { mutableStateOf(false) }
    val feedState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    HideBarWhileScrollingDown(feedState)

    // Back to the top stays for as long as the feed is away from it - not just while the bar is
    // hidden. Scrolling up brings the bar back before it brings the feed home, and the way up has
    // to stay reachable for the whole of that: it leaves only at the very top, where it would do
    // nothing.
    val atTop = feedState.firstVisibleItemIndex == 0 && feedState.firstVisibleItemScrollOffset == 0
    val showBackToTop = !atTop
    val appear = remember { Animatable(0f) }
    LaunchedEffect(showBackToTop) {
        appear.animateTo(if (showBackToTop) 1f else 0f, tween(durationMillis = 220))
    }

    Box(Modifier.fillMaxSize()) {
        SearchScreen(state = state, actions = actions, listState = feedState)
        Column(
            // Lifted clear of the floating pill, which is drawn over this page: the pill's own
            // height, the margin it keeps from the window edge, and a gap above it - and lowered
            // by exactly that band whenever the pill has gone, so the buttons follow it down.
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = Spacing.lg,
                    bottom = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.md,
                )
                .offset {
                    IntOffset(
                        x = 0,
                        y = ((1f - FeedChrome.barFraction) *
                            (BottomNavBarHeight + BottomNavBarFloatingMargin).toPx()).roundToInt(),
                    )
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (showBackToTop || appear.value > 0.01f) {
                BackToTopButton(
                    onClick = { scope.launch { feedState.animateScrollToItem(0) } },
                    modifier = Modifier.graphicsLayer {
                        // Rises out of the search button it sits on, rather than fading in place.
                        val progress = appear.value
                        alpha = progress
                        val scale = 0.6f + 0.4f * progress
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - progress) * 40.dp.toPx()
                    },
                )
            }
            // Above the search button, the other way of watching this feed: one short at a time,
            // swiped from one to the next.
            ShortsButton(onClick = { backStack.add(Route.Shorts) })
            FloatingActionButton(
                onClick = { searchSheetOpen = true },
            ) {
                // The magnifier: this is the way into the search sheet, not a refresh.
                IconSearch()
            }
        }
        if (searchSheetOpen) {
            SearchSheet(
                state = state,
                actions = actions,
                onDismiss = { searchSheetOpen = false },
            )
        }
    }
}

/** The little button above the search one: smaller than a FAB, the size of a touch target. */
private val BackToTopSize = 44.dp

/** How far the feed must travel in one direction before the bar answers. */
private const val BAR_SCROLL_THRESHOLD = 80f

/**
 * Reads the feed's scroll direction and publishes it to [FeedChrome].
 *
 * A direction, not a position: the bar hides once the feed has run down by
 * [BAR_SCROLL_THRESHOLD] and comes back on the same distance upwards, so resting mid-list
 * decides nothing and a jitter between two offsets decides nothing either. Back at the very top
 * the bar is always shown.
 */
@Composable
private fun HideBarWhileScrollingDown(state: LazyListState) {
    LaunchedEffect(state) {
        var previousIndex = state.firstVisibleItemIndex
        var previousOffset = state.firstVisibleItemScrollOffset
        var travelled = 0
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                val atTop = index == 0 && offset == 0
                val delta = if (index != previousIndex) {
                    (index - previousIndex) * 1_000
                } else {
                    offset - previousOffset
                }
                previousIndex = index
                previousOffset = offset
                if (atTop) {
                    travelled = 0
                    FeedChrome.barHidden = false
                    return@collect
                }
                travelled = if (travelled != 0 && (travelled > 0) == (delta > 0)) {
                    travelled + delta
                } else {
                    delta
                }
                when {
                    travelled > BAR_SCROLL_THRESHOLD -> FeedChrome.barHidden = true
                    travelled < -BAR_SCROLL_THRESHOLD -> FeedChrome.barHidden = false
                }
            }
    }
}

/** The way into the vertical feed: the same small button as the way back up, one row below it. */
@Composable
private fun ShortsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(BackToTopSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            IconPlay(tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The way back up: a small button that appears above the search button once the feed has run
 * away from its top, and that takes the place the navigation bar left.
 */
@Composable
private fun BackToTopButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(BackToTopSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            IconArrowUpward(tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
