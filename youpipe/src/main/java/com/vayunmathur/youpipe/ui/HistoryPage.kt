package com.vayunmathur.youpipe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import com.vayunmathur.library.ui.AlertDialog
import com.vayunmathur.library.ui.Checkbox
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.FloatingActionButton
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.TextButton
import com.vayunmathur.library.ui.adaptiveGridCells
import com.vayunmathur.library.ui.isExpandedWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.vayunmathur.library.ui.IconDelete
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.youpipe.R
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryPage(backStack: NavBackStack<Route>, youPipeViewModel: YouPipeViewModel) {
    val history by youPipeViewModel.historyVideosByRecency.collectAsState()

    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    val inSelectionMode = selectedIds.isNotEmpty()

    // Back is the only way out of a selection now that there is no top bar to
    // host a cancel button.
    BackHandler(enabled = inSelectionMode) { selectedIds = emptySet() }

    // No top bar at all: clearing all history lives in Settings, and deleting a
    // selection is a FAB, so the list keeps the full height of the screen.
    // On expanded widths the list is a LazyVerticalGrid — which LazyListScaffold cannot
    // host — so that path uses a bar-less AppScaffold below.
    if (isExpandedWidth()) {
        com.vayunmathur.library.ui.AppScaffold(
            topBar = {},
            floatingActionButton = {
                if (inSelectionMode) {
                    FloatingActionButton(onClick = {
                        youPipeViewModel.deleteHistoryVideos(selectedIds.toList())
                        selectedIds = emptySet()
                    }) {
                        IconDelete()
                    }
                }
            },
        ) { paddingValues ->
            LazyVerticalGrid(
                columns = adaptiveGridCells(320.dp),
                modifier = Modifier.padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (history.isEmpty()) {
                    item(key = "history-empty", span = { GridItemSpan(maxLineSpan) }) {
                        HistoryEmptyState(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = Spacing.xxl),
                        )
                    }
                }
                items(history, key = { it.id }) { historyItem ->
                    HistoryGridCell(
                        backStack = backStack,
                        youPipeViewModel = youPipeViewModel,
                        videoInfo = historyItem.videoItem,
                        isSelected = historyItem.id in selectedIds,
                        inSelectionMode = inSelectionMode,
                        onToggleSelection = {
                            selectedIds = if (historyItem.id in selectedIds) selectedIds - historyItem.id
                            else selectedIds + historyItem.id
                        },
                    )
                }
            }
        }
        return
    }
    // The phone list is the feed's: the same cards, in one column, on the page's own ground - a video already
    // watched is still a video with a picture, a title and its stats, and the feed is where that
    // shape was decided. The resume bar on the capture is what makes the difference: it says how
    // much of it there is behind you.
    val context = LocalContext.current
    LazyListScaffold(
        containerColor = MaterialTheme.colorScheme.background,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        floatingActionButton = {
            if (inSelectionMode) {
                FloatingActionButton(onClick = {
                    youPipeViewModel.deleteHistoryVideos(selectedIds.toList())
                    selectedIds = emptySet()
                }) {
                    IconDelete()
                }
            }
        },
    ) {
        if (history.isEmpty()) {
            item(key = "history-empty") {
                HistoryEmptyState(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.xxl),
                )
            }
        }
        items(history, key = { it.id }) { historyItem ->
                val isSelected = historyItem.id in selectedIds
                Box(Modifier.padding(horizontal = Spacing.md)) {
                    VideoFeedCard(
                        row = videoRowState(
                            context = context,
                            videoInfo = historyItem.videoItem,
                            showAuthor = true,
                            percentWatched = watchedPercent(
                                historyItem.progress,
                                historyItem.videoItem.duration,
                            ),
                        ),
                        // Selecting is a mode: while it is on, a tap picks the entry instead of
                        // opening it, which is what it did when this list was a row of thumbnails.
                        openVideo = { videoID ->
                            if (inSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - historyItem.id
                                else selectedIds + historyItem.id
                            } else {
                                backStack.add(Route.VideoPage(videoID))
                            }
                        },
                        titleSharedKey = "youpipe-video-title-${historyItem.videoItem.videoID}",
                        onLongClick = { selectedIds = selectedIds + historyItem.id },
                    )
                    if (inSelectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = {
                                selectedIds = if (isSelected) selectedIds - historyItem.id
                                else selectedIds + historyItem.id
                            },
                            modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.sm),
                        )
                    }
                }
            }
    }
}

/**
 * One history entry in the expanded grid: the video stacked vertically with a selection
 * checkbox overlaid while selecting. Split from [HistoryPage]'s list row because the grid
 * cell stacks text under the thumbnail and cannot share the row layout.
 */
@Composable
private fun HistoryGridCell(
    backStack: NavBackStack<Route>,
    youPipeViewModel: YouPipeViewModel,
    videoInfo: VideoInfo,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onToggleSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        VideoItem(
            backStack, youPipeViewModel, videoInfo, true,
            modifier = Modifier.combinedClickable(
                onClick = {
                    if (inSelectionMode) {
                        onToggleSelection()
                    } else {
                        backStack.add(Route.VideoPage(videoInfo.videoID))
                    }
                },
                onLongClick = { onToggleSelection() },
            ),
            backupOnClick = false,
            trailingContent = if (inSelectionMode) {
                {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelection() },
                    )
                }
            } else null,
            // No shared-element key here: several grids can be composed at once and one
            // key needs one origin (see VideoRow's titleSharedKey note).
            vertical = true,
        )
    }
}

/** How big the empty state's shape is, and the mark sitting inside it. */
private val EmptyShapeSize = 128.dp
private val EmptyMarkSize = 72.dp

/**
 * "Nothing in here yet": a Material shape holding the app's own mark, and what would fill it.
 *
 * The same two sentences the TV layout says, said with the picture a phone empty state can
 * afford: the mark is the app itself, on one of the expressive shapes rather than in a grey
 * circle, so an empty screen still looks like this app and not like a missing screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(EmptyShapeSize)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.veyro_mark),
                contentDescription = null,
                modifier = Modifier.size(EmptyMarkSize),
            )
        }
        Text(
            stringResource(R.string.history_empty_title),
            modifier = Modifier.padding(top = Spacing.lg),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.history_empty_message),
            modifier = Modifier.padding(top = Spacing.sm, start = Spacing.xxl, end = Spacing.xxl),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
