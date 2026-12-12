package com.vayunmathur.youpipe.ui
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import com.vayunmathur.library.ui.LinearProgressIndicator
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.adaptiveGridCells
import com.vayunmathur.library.ui.isExpandedWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.youpipe.platform.SubscriptionFeedActions
import com.vayunmathur.youpipe.platform.SubscriptionFeedUiState


@Composable
fun SubscriptionVideosScreen(
    state: SubscriptionFeedUiState,
    actions: SubscriptionFeedActions,
) {
    AppScaffold(topBar = {}) { paddingValues ->
        if (isExpandedWidth() && !state.isLoading && state.fetchProgress !in 0f..1f) {
            // Desktop: the feed fills the window with an adaptive grid instead of
            // stretching one column across it. Loading states stay a list below.
            LazyVerticalGrid(
                columns = adaptiveGridCells(320.dp),
                modifier = Modifier.padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.videos, key = { it.videoID }) { row ->
                    FeedVideoRow(
                        row = row,
                        openVideo = actions::openVideo,
                        titleSharedKey = "youpipe-video-title-${row.videoID}",
                    )
                }
            }
            return@AppScaffold
        }
        LazyColumn(Modifier.padding(paddingValues)) {
            if (state.fetchProgress in 0f..1f) {
                item {
                    LinearProgressIndicator({ state.fetchProgress }, modifier = Modifier.fillMaxWidth().padding(16.dp))
                }
            }
            if (state.isLoading) {
                // Shown before the first DB emission arrives, so the screen reads as working
                // rather than as an empty feed.
                item {
                    MorphLoadingPlaceholder(Modifier.padding(vertical = 48.dp))
                }
            } else {
                items(state.videos, key = { it.videoID }) { row ->
                    VideoRow(
                        row = row,
                        modifier = Modifier.invisibleClickable { actions.openVideo(row.videoID) },
                        titleSharedKey = "youpipe-video-title-${row.videoID}",
                    )
                }
            }
        }
    }
}
