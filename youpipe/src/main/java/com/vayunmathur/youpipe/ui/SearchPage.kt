package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.vayunmathur.library.ui.FloatingActionButton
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
    Box(Modifier.fillMaxSize()) {
        SearchScreen(state = state, actions = actions)
        FloatingActionButton(
            onClick = { searchSheetOpen = true },
            // Lifted clear of the floating pill, which is drawn over this page: the pill's
            // own height, the margin it keeps from the window edge, and a gap above it.
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = Spacing.lg,
                    bottom = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.md,
                ),
        ) {
            // The magnifier: this is the way into the search sheet, not a refresh.
            IconSearch()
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
