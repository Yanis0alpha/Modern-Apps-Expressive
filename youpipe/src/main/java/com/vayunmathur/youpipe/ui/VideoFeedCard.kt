package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.DropdownMenu
import com.vayunmathur.library.ui.DropdownMenuItem
import com.vayunmathur.library.ui.HorizontalDivider
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconMoreVert
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.library.util.sharedText
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * One video in the phone home feed: a full-width card built out of two attached segments.
 *
 * The shape is a vertical connected button group (`kind: connected`, `orientation: vertical`)
 * scaled up to a feed: the 16:9 capture is the first segment, the title/channel/stats panel the
 * second. The segments share their edge - no gap between the capture and the panel, one rounded
 * rectangle on the outside - and a hairline [HorizontalDivider] marks the joint the way a
 * connected group's shared border does. The panel supplies its own [Spacing.md] padding, which
 * is what keeps the title off the capture: joined, but not glued.
 *
 * The capture is drawn through [VideoThumbnail], the same block [VideoRow] uses, so the
 * placeholder and the resume bar behave identically in both layouts.
 *
 * Stateless, like [VideoRow]: every string it draws is already formatted by `videoRowState`.
 * The whole card opens the video; only the overflow button takes its own tap.
 */
@Composable
fun VideoFeedCard(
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
        modifier
            .clip(RoundedCornerShape(THUMBNAIL_CORNER))
            // The brightest neutral container: a Material You tone that still reads as a card
            // against a black feed background, where surfaceContainerLow disappears into it.
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .invisibleClickable { openVideo(row.videoID) },
    ) {
        // First segment: the capture. The group's own clip rounds its top; its bottom is flat
        // so it meets the panel without a seam of background showing through.
        VideoThumbnail(
            row = row,
            modifier = Modifier.fillMaxWidth(),
            topCorner = THUMBNAIL_CORNER,
            bottomCorner = 0.dp,
        )
        // The shared border between two connected segments: the pieces stay attached, and this
        // hairline is what says where the capture ends and the info begins.
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        // Second segment: flat on top, rounded underneath by the group's clip, with its own
        // padding so the title never touches the capture.
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (titleSharedKey == null) Modifier else Modifier.sharedText(titleSharedKey),
                )
                val author = row.author?.takeIf { it.isNotBlank() }
                if (author != null) {
                    Text(
                        author,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
            if (overflowActions.isNotEmpty()) {
                OverflowMenu(overflowActions)
            }
        }
    }
}

/** The card's only nested tap target: the per-channel menu, as in [VideoRow]. */
@Composable
private fun OverflowMenu(actions: List<Pair<String, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            IconMoreVert()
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
