package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconEdit
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text

/**
 * The feed card's geometry, turned down a column: 24 dp on the outside of the stack, 4 dp on the
 * edges that face each other, and [SubscriptionTileGap] between two tiles.
 *
 * The feed splits one card into a capture and a panel and joins them this way; here every item of
 * a section is one of those pieces, so a list of groups - or of channels - reads as one connected
 * group of buttons rather than as a row of unrelated rows.
 */
private val STACK_CORNER_OUTER = 24.dp
private val STACK_CORNER_INNER = 4.dp

/** The feed's 2 dp: enough to separate two tiles without detaching them. */
internal val SubscriptionTileGap = 2.dp

/** How tall every tile in either stack is. */
private val SubscriptionTileHeight = 56.dp

/**
 * The shape of the tile at [index] in a stack of [count].
 *
 * The ends of the stack are round and everything between them is squared off towards its
 * neighbours, which is what makes the stack read as one thing. A single tile is round all over.
 */
internal fun subscriptionTileShape(index: Int, count: Int): Shape {
    val top = if (index <= 0) STACK_CORNER_OUTER else STACK_CORNER_INNER
    val bottom = if (index >= count - 1) STACK_CORNER_OUTER else STACK_CORNER_INNER
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * One tile of a subscriptions stack: a group, a channel, or "all subscriptions".
 *
 * A row-shaped button, on the feed's card tone - so the page keeps the feed's language without
 * pretending a group has a picture to show. The trailing pencil is optional: a channel is not
 * renamed from here, a group is.
 */
@Composable
internal fun SubscriptionTile(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    avatarURL: String? = null,
    avatarModifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SubscriptionTileHeight)
                .padding(start = Spacing.lg, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (avatarURL != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(avatarURL).build(),
                    contentDescription = null,
                    avatarModifier.size(24.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(Spacing.md))
            }
            Text(
                title,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.md),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    IconEdit()
                }
            }
        }
    }
}
