package com.vayunmathur.library.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A lightweight, non-swiping tab row - the "product tabs" look (travel). For swipeable page
 * hosting use [TabbedPagerScaffold].
 *
 * A [ButtonGroup] rather than a row of chips: the choices are one control, so they should read
 * as one object. The group also owns its own overflow menu, which is why this no longer needs
 * to scroll horizontally - a label that does not fit becomes a menu entry instead of scrolling
 * off the edge where it is easy to miss.
 */
@Composable
fun ChipTabRow(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    ButtonGroup(modifier = modifier.padding(horizontal = Spacing.lg)) {
        tabs.forEachIndexed { index, label ->
            toggleableItem(
                checked = selected == index,
                label = label,
                onCheckedChange = { onSelect(index) },
            )
        }
    }
}
