package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.EmptyState
import com.vayunmathur.library.ui.LocalBottomBarClearance
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.SearchActions
import com.vayunmathur.youpipe.platform.SearchUiState

/**
 * Stateless home screen: the recommendation feed, and nothing else.
 *
 * Search is not drawn here. It lives in [SearchSheet], which the home screen's button opens, so
 * this screen owns no text field and no expandable search overlay: while both existed, the
 * sheet's field and the page's field were composed at once, and typing in one handed focus to
 * the other mid-sentence.
 *
 * Everything the user taps inside the screen goes through [actions]. A preview can hand it a
 * freshly-remembered stack.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    actions: SearchActions,
    /** The phone feed's scroll position, so the page can hide its chrome as it runs down. */
    listState: LazyListState = rememberLazyListState(),
) {
    // Pulling at the very top refreshes in place: the rows on screen stay, the morph shows at
    // the top, and the feed only shows the full-page indicator while it has nothing to show yet.
    val refreshing = state.recommendationsLoading && state.recommendations.isNotEmpty()
    AppScaffold(
        // No bar of its own: with the top bar empty, Scaffold's own insets still keep the feed
        // clear of the status bar.
        topBar = {},
        isRefreshing = refreshing,
        onRefresh = actions::refresh,
        refreshIndicator = { pull -> MorphPullIndicator(pull, isRefreshing = refreshing) },
    ) { paddingValues ->
        // The feed is the one page that runs under the pill: it keeps the whole window, and
        // clears the bar in its list instead, so cards still pass behind it while it is there
        // and the last one can be brought out from under it.
        val direction = LocalLayoutDirection.current
        val feedPad = PaddingValues(
            start = paddingValues.calculateStartPadding(direction),
            top = paddingValues.calculateTopPadding(),
            end = paddingValues.calculateEndPadding(direction),
            bottom = 0.dp,
        )
        if (state.recommendationsLoading && state.recommendations.isEmpty()) {
            // The feed's first emission is on its way: the app's morphing indicator, centred,
            // rather than a word that could be mistaken for an empty feed.
            MorphLoadingPlaceholder(
                Modifier.fillMaxSize().padding(feedPad),
            )
        } else if (state.recommendations.isEmpty()) {
            // An empty feed is when a refresh matters most, and a pull needs something scrollable
            // to come from: the empty state is a one-item list filling the window rather than a
            // fixed box, so the gesture still exists when there is nothing to show.
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(feedPad),
            ) {
                item(key = "feed-empty") {
                    EmptyState(
                        title = stringResource(R.string.empty_recommendations),
                        modifier = Modifier.fillParentMaxSize(),
                    )
                }
            }
        } else if (isExpandedWidth()) {
            FeedGrid(
                rows = state.recommendations,
                key = { it.videoID },
                modifier = Modifier.fillMaxSize().padding(feedPad),
            ) { row ->
                FeedVideoRow(
                    row = row,
                    openVideo = actions::openVideo,
                    titleSharedKey = "youpipe-video-title-${row.videoID}",
                    overflowActions = listOf(
                        stringResource(R.string.action_not_interested) to { actions.notInterested(row.channelKey) },
                        stringResource(R.string.action_more_like_this) to { actions.moreLikeThis(row.channelKey) },
                        stringResource(R.string.action_pin_channel) to { actions.pinChannel(row.channelKey) },
                        stringResource(R.string.action_block_channel) to { actions.blockChannel(row.channelKey) },
                    ),
                )
            }
        } else {
            // Phone home: one video per row, full width, each one a card of two attached
            // segments ([VideoFeedCard]); expanded widths keep the adaptive FeedGrid above.
            LazyColumn(
                state = listState,
                // The page's own ground behind the cards, so the card silhouette, the seam and
                // the corner radii stay legible in either brightness.
                modifier = Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(feedPad),
                contentPadding = PaddingValues(
                    start = Spacing.md,
                    end = Spacing.md,
                    top = Spacing.sm,
                    bottom = Spacing.sm + LocalBottomBarClearance.current,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                items(state.recommendations, key = { it.videoID }) { row ->
                    VideoFeedCard(
                        row = row,
                        openVideo = actions::openVideo,
                        // The feed is now the only place a title is keyed: the search overlay
                        // that used to compete with it is gone.
                        titleSharedKey = "youpipe-video-title-${row.videoID}",
                        overflowActions = listOf(
                            stringResource(R.string.action_not_interested) to { actions.notInterested(row.channelKey) },
                            stringResource(R.string.action_more_like_this) to { actions.moreLikeThis(row.channelKey) },
                            stringResource(R.string.action_pin_channel) to { actions.pinChannel(row.channelKey) },
                            stringResource(R.string.action_block_channel) to { actions.blockChannel(row.channelKey) },
                        ),
                    )
                }
            }
        }
    }
}
