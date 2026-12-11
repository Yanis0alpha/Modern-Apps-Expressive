package com.vayunmathur.library.ui

import androidx.compose.runtime.Composable
import com.vayunmathur.library.util.BottomNavBar
import com.vayunmathur.library.util.BottomNavBarItem
import com.vayunmathur.library.util.FloatingBottomNavBar
import com.vayunmathur.library.util.NavKey

/**
 * How the route-backed [TabbedPagerScaffold] draws its app-level bottom bar on compact and
 * medium windows. Expanded windows show a [NavigationRail] instead and ignore this.
 */
enum class BottomBarPresentation {
    /** The shared docked [BottomNavBar]: full width, its system inset inside, every tab labelled. */
    Docked,

    /**
     * A [FloatingBottomNavBar]: a pill inset from the window edges and lifted above the system
     * navigation inset, with **only the selected tab labelled**. The bar then spends its width
     * on the destination you are actually on; the others stay icon-only and get their label
     * back the moment they are selected.
     */
    Floating,
}

/**
 * The route-backed scaffold's bottom bar, built once so the two presentations cannot drift
 * apart: same items, same order, same selection semantics - only the container and the label
 * policy differ.
 */
@Composable
internal fun <T : NavKey> RouteBottomNavBar(
    tabs: List<RouteTab<T>>,
    current: T,
    onSelect: (RouteTab<T>) -> Unit,
    presentation: BottomBarPresentation,
) {
    when (presentation) {
        BottomBarPresentation.Docked -> BottomNavBar {
            RouteBottomNavItems(tabs, current, onSelect, selectedLabelOnly = false)
        }

        BottomBarPresentation.Floating -> FloatingBottomNavBar {
            RouteBottomNavItems(tabs, current, onSelect, selectedLabelOnly = true)
        }
    }
}

/**
 * One [BottomNavBarItem] per tab. Emits no layout node of its own, so the items still sit
 * directly in the bar's row.
 */
@Composable
private fun <T : NavKey> RouteBottomNavItems(
    tabs: List<RouteTab<T>>,
    current: T,
    onSelect: (RouteTab<T>) -> Unit,
    selectedLabelOnly: Boolean,
) {
    tabs.forEach { tab ->
        val selected = tab.route == current
        BottomNavBarItem(
            selected = selected,
            onClick = { onSelect(tab) },
            icon = tab.icon ?: {},
            // Null is the bar's "icon-only": an unselected tab keeps its icon and drops its
            // name, and the selected one is the only tab drawing a label.
            label = tab.label.takeIf { !selectedLabelOnly || selected },
        )
    }
}
