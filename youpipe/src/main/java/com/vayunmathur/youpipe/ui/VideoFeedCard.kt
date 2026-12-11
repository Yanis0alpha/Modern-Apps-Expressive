package com.vayunmathur.youpipe.ui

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.DropdownMenu
import com.vayunmathur.library.ui.DropdownMenuItem
import com.vayunmathur.library.ui.IconButton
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
 * One video in the phone home feed: a full-width card built out of two attached segments.
 *
 * The top segment is the 16:9 capture, rounded at its top corners only; the bottom segment is
 * the title/channel/stats panel, flat where it meets the capture and rounded underneath. The
 * unrounded, gapless seam is what makes the two pieces read as one group of segments - the
 * connected shape Material 3 Expressive gives a button group - rather than two cards that
 * merely sit next to each other.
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
    Column(modifier.invisibleClickable { openVideo(row.videoID) }) {
        VideoThumbnail(
            row = row,
            modifier = Modifier.fillMaxWidth(),
            topCorner = THUMBNAIL_CORNER,
            bottomCorner = 0.dp,
        )
        // Attached to the capture above: no gap, no top corners, and the same radius the
        // capture carries on top so the card still closes as one rounded rectangle.
        Surface(
            shape = RoundedCornerShape(bottomStart = THUMBNAIL_CORNER, bottomEnd = THUMBNAIL_CORNER),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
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
