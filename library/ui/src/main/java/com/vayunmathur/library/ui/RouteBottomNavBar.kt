package com.vayunmathur.library.ui

import androidx.compose.runtime.Composable
import com.vayunmathur.library.util.BottomNavBar
import com.vayunmathur.library.util.BottomNavBarItem
import com.vayunmathur.library.util.FloatingBottomNavBar
import com.vayunmathur.library.util.FloatingBottomNavBarItem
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
     * navigation inset, drawn **over** the page rather than in a bottom-bar slot, with **only
     * the selected tab labelled** - and that label sits beside its icon, not under it.
     */
    Floating,
}

/**
 * The route-backed scaffold's bottom bar. Both presentations list the same tabs in the same
 * order with the same selection semantics; only the container and the label policy differ.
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
            tabs.forEach { tab ->
                BottomNavBarItem(
                    selected = tab.route == current,
                    onClick = { onSelect(tab) },
                    icon = tab.icon ?: {},
                    label = tab.label,
                )
            }
        }

        BottomBarPresentation.Floating -> FloatingBottomNavBar {
            tabs.forEach { tab ->
                val selected = tab.route == current
                FloatingBottomNavBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = tab.icon ?: {},
                    // A null label is the bar's "icon-only": an unselected destination keeps its
                    // icon, and only the selected one draws its name beside its icon.
                    label = tab.label.takeIf { selected },
                )
            }
        }
    }
}
