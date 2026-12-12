package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconDownload
import com.vayunmathur.library.ui.IconList
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.VideoRowState

/** One of the library's two pinned folders: the ones that are always there. */
internal enum class SavedFolder { WatchLater, Downloads }

/** The folder's name, as the page and the sheet both know it. */
@Composable
internal fun SavedFolder.title(): String = when (this) {
    SavedFolder.WatchLater -> stringResource(R.string.playlist_watch_later)
    SavedFolder.Downloads -> stringResource(R.string.title_downloads)
}

/** What an empty folder says: the words, and the shape they sit under. */
@Composable
private fun SavedFolder.emptyMessage(): String = when (this) {
    SavedFolder.WatchLater -> stringResource(R.string.watch_later_empty)
    SavedFolder.Downloads -> stringResource(R.string.downloads_empty)
}

@Composable
private fun SavedFolder.emptyIcon(modifier: Modifier = Modifier) = when (this) {
    SavedFolder.WatchLater -> IconList(modifier)
    SavedFolder.Downloads -> IconDownload(modifier)
}

/**
 * One of the library's two folders, opened over it: a name, then the videos it holds as the
 * feed's cards.
 *
 * A sheet rather than a page for the same reason the search results live in one - looking into a
 * folder is a glance, and a glance should not cost the library behind it. The cards are the
 * feed's own, so a video looks the same everywhere it is listed; tapping one closes the sheet on
 * its way to the player.
 *
 * An empty folder is not a blank sheet: it is the folder's own shape - the M3 extra-large corner,
 * on the same tone as the tiles - holding the folder's icon, with a line under it saying what is
 * missing. The shape is what makes an empty screen look deliberate rather than broken.
 */
@Composable
internal fun SavedFolderSheet(
    folder: SavedFolder,
    rows: List<VideoRowState>,
    onOpenVideo: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxHeight(0.9f)) {
            Text(
                folder.title(),
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    bottom = Spacing.sm,
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            if (rows.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(96.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            folder.emptyIcon(Modifier.size(40.dp))
                        }
                    }
                    Spacer(Modifier.height(Spacing.lg))
                    Text(
                        folder.emptyMessage(),
                        modifier = Modifier.padding(horizontal = Spacing.lg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    items(rows, key = { it.videoID }) { row ->
                        VideoFeedCard(row = row, openVideo = onOpenVideo)
                    }
                }
            }
        }
    }
}
