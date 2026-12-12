package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.FloatingActionButton
import com.vayunmathur.library.ui.IconAdd
import com.vayunmathur.library.ui.IconDownload
import com.vayunmathur.library.ui.IconDragHandle
import com.vayunmathur.library.ui.IconList
import com.vayunmathur.library.ui.ListItem
import com.vayunmathur.library.ui.ListItemDefaults
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.ReorderableItem
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.rememberReorderableLazyListState
import com.vayunmathur.library.ui.reorderDragHandle
import com.vayunmathur.library.ui.animatedDp
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.library.util.sharedText
import com.vayunmathur.youpipe.R
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

/**
 * The Saved library: a list of playlists. The first two rows are always pinned —
 * Downloads (the existing [DownloadedVideosPage], not a real playlist) and the mandatory
 * Watch later playlist — followed by the user's own reorderable playlists.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun SavedPage(backStack: NavBackStack<Route>, youPipeViewModel: YouPipeViewModel) {
    val playlists by youPipeViewModel.playlists.collectAsStateWithLifecycle()
    val downloadedVideos by youPipeViewModel.downloadedVideos.collectAsStateWithLifecycle()
    val allPlaylistItems by youPipeViewModel.allPlaylistItems.collectAsStateWithLifecycle()

    val watchLater = playlists.firstOrNull { it.mandatory }
    val userPlaylists = playlists.filter { !it.mandatory }

    val counts = remember(allPlaylistItems) { allPlaylistItems.groupingBy { it.playlistId }.eachCount() }

    // Rows rendered above the reorderable section: Downloads (always) + Watch later (if seeded).
    val pinnedCount = 1 + (if (watchLater != null) 1 else 0)

    val hapticFeedback = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    var localData by remember { mutableStateOf(userPlaylists) }
    var hasDragged by remember { mutableStateOf(false) }

    val reorderState = rememberReorderableLazyListState(listState, onMove = { from, to ->
        val fromIdx = from.index - pinnedCount
        val toIdx = to.index - pinnedCount
        if (fromIdx in localData.indices && toIdx in localData.indices) {
            val mutableList = localData.toMutableList()
            val prevIdx = if (toIdx > fromIdx) toIdx else toIdx - 1
            val nextIdx = if (toIdx > fromIdx) toIdx + 1 else toIdx
            val prevPos = localData.getOrNull(prevIdx)?.position
            val nextPos = localData.getOrNull(nextIdx)?.position
            val resultPosition = when {
                prevPos == null -> (nextPos ?: 0.0) - 50.0
                nextPos == null -> prevPos + 50.0
                else -> (prevPos + nextPos) / 2.0
            }
            val movedItem = mutableList.removeAt(fromIdx).withPosition(resultPosition)
            mutableList.add(toIdx, movedItem)
            localData = mutableList
            hasDragged = true
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    })

    LaunchedEffect(userPlaylists) {
        if (!reorderState.isAnyItemDragging) {
            localData = userPlaylists
        }
    }

    val isDragging = reorderState.isAnyItemDragging
    LaunchedEffect(isDragging) {
        if (!isDragging && hasDragged) {
            youPipeViewModel.playlistOps.reorderPlaylists(localData)
            hasDragged = false
        }
    }

    val folderCount = 1 + (if (watchLater != null) 1 else 0)
    var openFolder by remember { mutableStateOf<SavedFolder?>(null) }
    // Watched "later" first, then the downloads: the order the library reads in.
    val watchLaterItems = remember(allPlaylistItems, watchLater?.id) {
        allPlaylistItems.filter { it.playlistId == watchLater?.id }.sortedBy { it.position }
    }
    val context = LocalContext.current

    // On black like the feed and the history, with the title in a pill floating over the list
    // rather than on a top bar - there is no back arrow to host, and a bar would take a band of
    // the window the list cannot scroll into.
    //
    // Below it, the two folders the library always has, as one connected stack: the feed's
    // corners and gaps turned down a column. Each opens as a sheet rather than as a page, so
    // looking into one does not leave the library.
    LazyListScaffold(
        containerColor = Color.Black,
        state = listState,
        overlay = {
            SavedPill(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = Spacing.sm),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { backStack.add(Route.CreatePlaylist) }) {
                IconAdd()
            }
        },
    ) {
            var folderIndex = 0
            if (watchLater != null) {
                val slot = folderIndex++
                item(key = "pinned-watch-later") {
                    StackedTile(
                        title = stringResource(R.string.playlist_watch_later),
                        supporting = pluralStringResource(
                            R.plurals.playlist_video_count,
                            counts[watchLater.id] ?: 0,
                            counts[watchLater.id] ?: 0,
                        ),
                        leading = { IconList() },
                        shape = stackedTileShape(slot, folderCount),
                        onClick = { openFolder = SavedFolder.WatchLater },
                        modifier = Modifier
                            .padding(horizontal = Spacing.md)
                            .padding(top = FoldersTopInset),
                    )
                }
            }
            val downloadsSlot = folderIndex
            item(key = "pinned-downloads") {
                StackedTile(
                    title = stringResource(R.string.title_downloads),
                    supporting = pluralStringResource(
                        R.plurals.playlist_video_count,
                        downloadedVideos.size,
                        downloadedVideos.size,
                    ),
                    leading = { IconDownload() },
                    shape = stackedTileShape(downloadsSlot, folderCount),
                    onClick = { openFolder = SavedFolder.Downloads },
                    modifier = Modifier
                        .padding(horizontal = Spacing.md)
                        .padding(top = if (watchLater == null) FoldersTopInset else StackedTileGap),
                )
            }

            // User playlists: reorderable via drag handle.
            items(localData, key = { it.id }) { playlist ->
                val dragging = reorderState.draggingKey == playlist.id
                val itemMod = if (dragging) {
                    Modifier
                        .zIndex(1f)
                        .graphicsLayer { translationY = reorderState.draggingItemTranslation }
                } else {
                    Modifier.animateItem()
                }
                ReorderableItem(reorderState, key = playlist.id, modifier = itemMod) { isDrag ->
                    val elevation = animatedDp(if (isDrag) 8.dp else 0.dp)
                    Surface(shadowElevation = elevation) {
                        ListItem(
                            leadingContent = { IconList() },
                            content = {
                                Text(
                                    playlist.name,
                                    modifier = Modifier.sharedText("youpipe-playlist-name-${playlist.id}"),
                                )
                            },
                            supportingContent = {
                                Text(pluralStringResource(R.plurals.playlist_video_count, counts[playlist.id] ?: 0, counts[playlist.id] ?: 0))
                            },
                            trailingContent = {
                                if (localData.size > 1) {
                                    // Drag handle demoted from IconButton: not a
                                    // button — reorderDragHandle owns the gesture.
                                    Box(
                                        modifier = Modifier.size(48.dp).reorderDragHandle(
                                            reorderState = reorderState,
                                            key = playlist.id,
                                            onDragStarted = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                            },
                                            onDragStopped = {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                            },
                                        ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IconDragHandle()
                                    }
                                }
                            },
                            modifier = Modifier.clickable {
                                backStack.add(Route.PlaylistDetail(playlist.id))
                            },
                            elevation = ListItemDefaults.elevation(elevation = elevation),
                        )
                    }
                }
            }
    }

    openFolder?.let { folder ->
        val rows = when (folder) {
            SavedFolder.Downloads -> downloadedVideos.map {
                videoRowState(context, it.videoItem, showAuthor = true)
            }
            SavedFolder.WatchLater -> watchLaterItems.map {
                videoRowState(context, it.videoItem, showAuthor = true)
            }
        }
        SavedFolderSheet(
            title = when (folder) {
                SavedFolder.Downloads -> stringResource(R.string.title_downloads)
                SavedFolder.WatchLater -> stringResource(R.string.playlist_watch_later)
            },
            rows = rows,
            onOpenVideo = { videoID ->
                openFolder = null
                backStack.add(Route.VideoPage(videoID))
            },
            onDismiss = { openFolder = null },
        )
    }
}

/** Which of the library's two pinned folders a sheet is showing. */
private enum class SavedFolder { WatchLater, Downloads }

/** Room for the floating title pill above the first folder. */
private val FoldersTopInset = 80.dp

/**
 * "Saved" in a pill, floating centred at the top of the library.
 *
 * Decoration, like the subscriptions bar: it names the page and takes no touch. A pill rather
 * than a bar because there is nothing to put beside the word.
 */
@Composable
private fun SavedPill(modifier: Modifier = Modifier) {
    Text(
        stringResource(UiR.string.saved),
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        style = MaterialTheme.typography.titleMedium,
    )
}
