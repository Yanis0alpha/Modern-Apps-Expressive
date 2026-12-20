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
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.FloatingActionButton
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.TextButton
import com.vayunmathur.library.ui.adaptiveGridCells
import com.vayunmathur.library.ui.isExpandedWidth
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconCheck
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.IconDelete
import com.vayunmathur.library.ui.IconHistory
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
    val haptic = LocalHapticFeedback.current
    // One way in and out of a pick, so the tick the finger feels and the tick the badge draws
    // cannot happen on different events.
    val toggleSelection: (Long) -> Unit = { id ->
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

    // A pick is left by the arrow in the pill turning into a cross, or by Back: the system
    // gesture has to mean what the arrow means.
    BackHandler(enabled = inSelectionMode) { selectedIds = emptySet() }

    // No band at the top, only pills: clearing all history lives in Settings, and deleting a
    // selection is a FAB, so the list runs under the arrow and the name rather than below a strip
    // of window spent on them.
    // On expanded widths the list is a LazyVerticalGrid — which LazyListScaffold cannot
    // host — so that path uses a bar-less AppScaffold below.
    if (isExpandedWidth()) {
        com.vayunmathur.library.ui.AppScaffold(
            topBar = {
                // The way out and the page's name: this is descended into from the Profile hub,
                // where it used to be a tab of its own with neither.
                TopPillBar(
                    start = { BackPill(backStack) },
                    centre = { TitlePill(stringResource(R.string.title_history)) },
                )
            },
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
                        onToggleSelection = { toggleSelection(historyItem.id) },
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
        topBar = {
            TopPillBar(
                start = {
                    // A pick is a mode of the page, so its own way out comes before the way out
                    // of the page: an arrow that threw the selection away would be a trap.
                    if (inSelectionMode) {
                        PillIconButton(onClick = { selectedIds = emptySet() }) { IconClose() }
                    } else {
                        BackPill(backStack)
                    }
                },
                centre = {
                    TitlePill(
                        if (inSelectionMode) {
                            stringResource(R.string.selected_count, selectedIds.size)
                        } else {
                            stringResource(R.string.title_history)
                        },
                    )
                },
            )
        },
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
                // While a pick is in progress everything not picked steps back, so the chosen
                // cards are the ones the eye lands on rather than one badge among many.
                val dim by animateFloatAsState(
                    targetValue = if (inSelectionMode && !isSelected) UnpickedAlpha else 1f,
                    animationSpec = tween(durationMillis = 180),
                    label = "history-card-alpha",
                )
                Box(
                    Modifier
                        .padding(horizontal = Spacing.md)
                        .graphicsLayer { alpha = dim },
                ) {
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
                                toggleSelection(historyItem.id)
                            } else {
                                backStack.add(Route.VideoPage(videoID))
                            }
                        },
                        titleSharedKey = "youpipe-video-title-${historyItem.videoItem.videoID}",
                        onLongClick = { toggleSelection(historyItem.id) },
                    )
                    if (inSelectionMode) {
                        SelectionBadge(
                            selected = isSelected,
                            onToggle = { toggleSelection(historyItem.id) },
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
                    SelectionBadge(selected = isSelected, onToggle = onToggleSelection)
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
            IconHistory(
                Modifier.size(EmptyMarkSize),
                tint = MaterialTheme.colorScheme.primary,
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

/** How faded everything unpicked goes while a pick is in progress. */
private const val UnpickedAlpha = 0.55f

/** The badge's size, and the tick drawn inside it. */
private val BadgeSize = 30.dp
private val BadgeTickSize = 18.dp

/**
 * The pick badge: a ring that fills, and a tick that arrives with a spring rather than appearing.
 *
 * A checkbox is the right control for a form and the wrong one for a photo of a video: it says
 * "this is a field" where the page means "this one is in your hand". So the badge is the app's
 * own - ringed, filling with the accent, popping its tick from nothing - and the tap is the
 * whole card, with a tick of haptics to match the one on screen.
 */
@Composable
private fun SelectionBadge(
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fill by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "badge-fill",
    )
    val ring by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(durationMillis = 160),
        label = "badge-ring",
    )
    val pop by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "badge-pop",
    )
    Box(
        modifier
            .size(BadgeSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f))
            .background(fill)
            .border(width = 2.dp, color = ring, shape = CircleShape)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        if (pop > 0.01f) {
            IconCheck(
                Modifier
                    .size(BadgeTickSize)
                    .graphicsLayer {
                        scaleX = pop
                        scaleY = pop
                        alpha = pop.coerceIn(0f, 1f)
                    },
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}
