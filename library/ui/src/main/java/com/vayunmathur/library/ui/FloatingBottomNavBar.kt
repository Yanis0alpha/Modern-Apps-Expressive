package com.vayunmathur.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.util.BottomNavBarHeight

/** Space a [FloatingBottomNavBar] keeps from the screen edges. */
private val FloatingMargin = 12.dp

/** Space the moving pill keeps from the bar's own top and bottom edges. */
private val FloatingPillInset = 6.dp

/** Shape of the bar and of its pill: a pill at any height, not a fixed corner radius. */
private val FloatingBarShape = RoundedCornerShape(percent = 50)

/** One destination in a [FloatingBottomNavBar]. */
data class FloatingNavItem(
    val label: String,
    val icon: @Composable () -> Unit,
)

/**
 * The docked `BottomNavBar` floated: the same items at the same [BottomNavBarHeight], inset from
 * the window edges and lifted on a shadow instead of spanning the full width.
 *
 * Unlike the docked bar this one is meant to be drawn **over** the content: a scaffold's
 * bottom-bar slot reserves a band of window that pages cannot scroll into, which would stop a
 * feed from running behind the bar.
 *
 * The system insets move outward here. A docked bar paints behind the navigation bar and pads
 * its own content for it; a floating one has to clear that inset entirely, so the padding is
 * applied outside the pill ([WindowInsets.navigationBars] united with the keyboard).
 *
 * Inside the bar there is exactly one [secondaryContainer] pill, and it travels. The pill is
 * positioned from the measured bounds of the selected item and animated with [animatedDp], so
 * selecting a destination slides it across the bar and, where the label is wider than the icon,
 * stretches it to the new width. The label of the selected destination is drawn beside its icon
 * - the bar's job is to spend its width on where you are, so the others stay icon-only.
 */
@Composable
fun FloatingBottomNavBar(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Item bounds in the bar's own coordinate space, measured rather than predicted: a label's
    // width depends on the text, the font scale and the script, so the pill has to be told.
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    val density = LocalDensity.current
    val selectedBounds = bounds[selectedIndex]
    val pillLeft = animatedDp(selectedBounds?.let { with(density) { it.left.toDp() } } ?: 0.dp)
    val pillWidth = animatedDp(selectedBounds?.let { with(density) { it.width.toDp() } } ?: 0.dp)

    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = FloatingMargin)
            .shadow(elevation = 6.dp, shape = FloatingBarShape, clip = false)
            .clip(FloatingBarShape)
            .background(colors.surfaceContainer),
    ) {
        // Declared before the row so it draws underneath the labels it is highlighting.
        Box(
            Modifier
                .offset(x = pillLeft)
                .width(pillWidth)
                .fillMaxHeight()
                .padding(vertical = FloatingPillInset)
                .clip(FloatingBarShape)
                .background(colors.secondaryContainer),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BottomNavBarHeight)
                .padding(horizontal = FloatingPillInset)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .onGloballyPositioned { coordinates ->
                            // Assembled from members only: `boundsInParent()` is an extension in
                            // this package, and a missing import for it fails the whole build.
                            val parent = coordinates.parentLayoutCoordinates
                            val origin = parent?.localPositionOf(coordinates, Offset.Zero) ?: Offset.Zero
                            val measured = Rect(
                                origin,
                                Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                            )
                            // Equal bounds arrive on every layout pass; writing them again would
                            // recompose the bar for nothing.
                            if (bounds[index] != measured) bounds[index] = measured
                        }
                        .clip(FloatingBarShape)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                        .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides if (selected) {
                            colors.onSecondaryContainer
                        } else {
                            colors.onSurfaceVariant
                        },
                    ) {
                        item.icon()
                        if (selected) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
