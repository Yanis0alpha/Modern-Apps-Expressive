package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * One of the library's two folders, opened over it: a name, then the videos it holds as the
 * feed's cards.
 *
 * A sheet rather than a page for the same reason the search results live in one - looking into a
 * folder is a glance, and a glance should not cost the library behind it. The cards are the
 * feed's own, so a video looks the same everywhere it is listed; tapping one closes the sheet on
 * its way to the player.
 */
@Composable
fun SavedFolderSheet(
    title: String,
    rows: List<VideoRowState>,
    onOpenVideo: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxHeight(0.9f)) {
            Text(
                title,
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    bottom = Spacing.sm,
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            if (rows.isEmpty()) {
                Text(
                    stringResource(R.string.playlist_empty),
                    modifier = Modifier.padding(Spacing.lg),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
