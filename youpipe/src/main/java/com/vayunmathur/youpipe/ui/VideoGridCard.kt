package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.DropdownMenu
import com.vayunmathur.library.ui.DropdownMenuItem
import com.vayunmathur.library.ui.IconMoreVert
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.library.util.sharedText
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * One video cell in the phone home grid: a 16:9 capture, then the title/stats block, then the
 * channel's own tile.
 *
 * The title/stats block and the channel tile sit on separate tonal surfaces with a
 * [Spacing.sm] gap between them instead of sharing one card - rounded, flat pieces that do not
 * touch, which is what reads as a group of buttons rather than a glued tile. The channel tile
 * and the overflow tile are one such group: same height, [Spacing.xs] apart.
 *
 * The capture is drawn through [VideoThumbnail], the same block the list row uses, so the
 * placeholder and the resume bar behave identically in both layouts.
 *
 * Stateless, like [VideoRow]: every string it draws is already formatted by
 * `videoRowState`. The whole card opens the video; only the overflow tile takes its own tap.
 */
@Composable
fun VideoGridCard(
    row: VideoRowState,
    openVideo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Morphs this card's title into the player's title. Passed in per call site for the same
     * single-origin reason as [VideoRow]: the feed and the search overlay are composed together,
     * so only one of them may key a given video.
     */
    titleSharedKey: Any? = null,
    overflowActions: List<Pair<String, () -> Unit>> = emptyList(),
) {
    Column(
        modifier = modifier.invisibleClickable { openVideo(row.videoID) },
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        VideoThumbnail(row = row, modifier = Modifier.fillMaxWidth())

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleSmall,
                    // Two lines reserved for every card so a one-line title does not make the
                    // next row's cells jump while the feed scrolls.
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (titleSharedKey == null) Modifier else Modifier.sharedText(titleSharedKey),
                )
                if (row.stats.isNotEmpty()) {
                    Text(
                        row.stats,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                row.reason?.let { reason ->
                    Text(
                        stringResource(R.string.recommendation_reason, reason),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        val author = row.author?.takeIf { it.isNotBlank() }
        if (author != null || overflowActions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (author != null) {
                    ChannelTile(author, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (overflowActions.isNotEmpty()) {
                    OverflowTile(overflowActions)
                }
            }
        }
    }
}

/** The channel's own piece: an initial dot plus the name on one flat tonal pill. */
@Composable
private fun ChannelTile(author: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(TILE_HEIGHT),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    author.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                author,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The overflow piece: the same flat tile as [ChannelTile], one icon wide. */
@Composable
private fun OverflowTile(actions: List<Pair<String, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(TILE_HEIGHT),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                IconMoreVert()
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { (label, onClick) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onClick()
                    },
                )
            }
        }
    }
}

/** Shared height of the two bottom pieces, so they read as one row of segments. */
private val TILE_HEIGHT = 38.dp
