package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text

/**
 * The feed card's geometry, turned down a column: 24 dp on the outside of the stack, 4 dp on the
 * edges that face each other, and [StackedTileGap] between two tiles.
 *
 * The feed splits one card into a capture and a panel and joins them this way; here every item of
 * a stack is one of those pieces, so a list of groups - or of channels, or of saved folders -
 * reads as one connected group of buttons rather than as a row of unrelated rows.
 */
private val STACK_CORNER_OUTER = 24.dp
private val STACK_CORNER_INNER = 4.dp

/** The feed's 2 dp: enough to separate two tiles without detaching them. */
internal val StackedTileGap = 2.dp

/** How tall every tile in a stack is, before its supporting line. */
private val StackedTileHeight = 56.dp

/**
 * The shape of the tile at [index] in a stack of [count].
 *
 * The ends of the stack are round and everything between them is squared off towards its
 * neighbours, which is what makes the stack read as one thing. A single tile is round all over.
 */
internal fun stackedTileShape(index: Int, count: Int): Shape {
    val top = if (index <= 0) STACK_CORNER_OUTER else STACK_CORNER_INNER
    val bottom = if (index >= count - 1) STACK_CORNER_OUTER else STACK_CORNER_INNER
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * The same geometry along a row instead of down a column: 24 dp on the ends of the group, 4 dp on
 * the edges that face each other. It is what makes a row of controls read as one control.
 */
internal fun connectedSegmentShape(index: Int, count: Int): Shape {
    val start = if (index <= 0) STACK_CORNER_OUTER else STACK_CORNER_INNER
    val end = if (index >= count - 1) STACK_CORNER_OUTER else STACK_CORNER_INNER
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

/**
 * One tile of a stack: a group, a channel, a saved folder.
 *
 * A row-shaped button on the feed's card tone - so a page keeps the feed's language without
 * pretending every entry has a picture to show. [leading] is whatever that entry has instead
 * (an avatar, an icon), [supporting] its second line, and [trailing] the one control it owns, if
 * any; the tile's own tap is the entry's main action.
 */
@Composable
internal fun StackedTile(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** What the title itself needs - a shared-element key, usually; nothing on most tiles. */
    titleModifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        // The group answers a press: this tile widens, its neighbours draw in, and all of it comes
        // back when the finger lifts.
        modifier = modifier.fillMaxWidth().then(Modifier.tileGroupGive()),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = StackedTileHeight)
                .padding(start = Spacing.lg, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(Spacing.md))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = Spacing.md),
            ) {
                Text(
                    title,
                    modifier = titleModifier,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing?.invoke()
        }
    }
}
