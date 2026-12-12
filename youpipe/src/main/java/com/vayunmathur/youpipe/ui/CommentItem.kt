package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconThumbDown
import com.vayunmathur.library.ui.IconThumbUp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text

/** A comment on its own, when nothing stacks it: round on every corner. */
@Composable
fun CommentItem(c: Comment) {
    CommentTile(c, RoundedCornerShape(24.dp))
}

/**
 * One comment as a tile of the stack: whoever stacks it decides its shape, so the list of
 * comments reads as one connected group the way the rest of the app does.
 */
@Composable
internal fun CommentTile(c: Comment, shape: Shape) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Column(
            Modifier.fillMaxWidth()
                .padding(start = Spacing.md, end = Spacing.sm)
                .padding(vertical = Spacing.md)
        ) {
            Text(
                c.author,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.xs))
            LinkifiedText(c.text, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(Spacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconThumbUp(Modifier.size(16.dp))
                Spacer(Modifier.width(Spacing.xs))
                Text(c.likes.toString(), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(Spacing.md))
                IconThumbDown(Modifier.size(16.dp))
            }
        }
    }
}
