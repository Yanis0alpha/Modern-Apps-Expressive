package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text

/**
 * The room a floating title pill needs above the first thing on its page: the pill's own height,
 * the status bar it clears, and the gap between the two.
 */
internal val TitlePillInset = 80.dp

/**
 * A page's name, in a pill, floating over its content.
 *
 * On the pages that have no back arrow to host there is nothing for a top bar to carry, and a bar
 * would reserve a band of the window the content can never scroll into. So the name floats: a
 * filled pill, centred, that the list slides underneath. Decoration - it names the page and takes
 * no touch.
 */
@Composable
internal fun TitlePill(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        style = MaterialTheme.typography.titleMedium,
        // A pill names the page; it does not grow one. A long name shortens instead.
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
