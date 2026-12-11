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
import androidx.compose.ui.Alignment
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
 * One video in the phone home feed: a full-width card built out of two pieces of one group.
 *
 * The shape is an expressive button group of the **standard** kind, scaled up to a feed: the
 * 16:9 capture and the title/channel/stats panel are each fully rounded at [CARD_CORNER] and
 * kept [GROUP_GAP] apart, so they are separated without being detached. No divider is drawn -
 * the gap is the separation, and the shared width, radius and alignment are what keep the pair
 * reading as one group rather than as two unrelated cards.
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
        modifier.invisibleClickable { openVideo(row.videoID) },
        verticalArrangement = Arrangement.spacedBy(GROUP_GAP),
    ) {
        // First piece: the capture, rounded on all four corners like every segment of a group.
        VideoThumbnail(row = row, modifier = Modifier.fillMaxWidth(), corner = CARD_CORNER)

        // Second piece: the info panel, same radius and same width, one small gap below the
        // capture, and its own padding so the title never sits on the piece's edge.
        Surface(
            shape = RoundedCornerShape(CARD_CORNER),
            // The brightest neutral container: a Material You tone that still reads as a card
            // against a black feed background, where surfaceContainerLow disappears into it.
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth(),
        ) {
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
}

/**
 * Corner radius of both pieces of a feed card. Rounder than the list rows' [THUMBNAIL_CORNER]
 * because a full-width card has the room for it, and because the two pieces must share it: the
 * shared radius is what keeps them reading as one group across their gap.
 */
private val CARD_CORNER = 24.dp

/**
 * The gap between two pieces of the same group.
 *
 * Small on purpose: wide enough that the pieces are visibly separate pieces, narrow enough
 * that the pair still reads as one unit. 0.dp here would attach them with no seam at all,
 * [Spacing.xs] would separate them into two cards.
 */
private val GROUP_GAP = 2.dp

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
