package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.youpipe.ui.StackedTileGap
import com.vayunmathur.youpipe.ui.stackedTileShape
import com.vayunmathur.youpipe.ui.tileGroupGive

/** How tall one action is: a thumb's target, not a menu row's. */
private val ActionHeight = 56.dp

/**
 * What the three dots open: a sheet, not a drop-down.
 *
 * A drop-down is a desktop's answer to "more" - it hangs off a small icon, over the thing it
 * belongs to, at the size of a menu from another decade. On a phone it puts four 48 dp rows in a
 * corner the thumb has to reach *up* for, over the very card the actions are about, and it looks
 * like a piece of the system that has nothing to do with this app.
 *
 * So the actions come from the edge of the screen instead, where the hand is. The sheet says what
 * it is about at the top - the video's own name, cut to two lines - and each action is a tile in
 * the app's connected stack: 56 dp, 24 dp on the outside of the group and 4 dp between, the same
 * geometry as the cards, the channels and the settings. The light comes from the bottom, the
 * scrim does not have to be fought, and nothing is covering the thing being acted on.
 */
@Composable
internal fun OverflowSheet(
    title: String?,
    actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    SheetFrame(onDismiss = onDismiss) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                modifier = Modifier.padding(
                    start = Spacing.xs,
                    end = Spacing.xs,
                    top = Spacing.xs,
                    bottom = Spacing.md,
                ),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions.forEachIndexed { index, (label, action) ->
            if (index > 0) Spacer(Modifier.height(StackedTileGap))
            Surface(
                onClick = {
                    onDismiss()
                    action()
                },
                modifier = Modifier.fillMaxWidth().then(Modifier.tileGroupGive()),
                shape = stackedTileShape(index, actions.size),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = ActionHeight)
                        .padding(horizontal = Spacing.lg),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}
