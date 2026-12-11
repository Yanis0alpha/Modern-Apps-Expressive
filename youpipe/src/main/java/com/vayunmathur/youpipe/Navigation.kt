package com.vayunmathur.youpipe

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vayunmathur.library.ui.BottomBarPresentation
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.TabbedPagerScaffold
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.library.util.MainNavigation
import com.vayunmathur.library.util.rememberNavBackStack
import com.vayunmathur.youpipe.platform.PlaybackHandoff
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.ui.MiniPlayer
import com.vayunmathur.youpipe.ui.detailEntries
import com.vayunmathur.youpipe.ui.dialogEntries
import com.vayunmathur.youpipe.ui.navigationTabs
import com.vayunmathur.youpipe.ui.settingsEntries
import com.vayunmathur.youpipe.ui.siblingEntries

@Composable
fun Navigation(initialBackStack: List<Route>, ypvm: YouPipeViewModel) {
    val backStack = rememberNavBackStack(initialBackStack)
    val tabs = navigationTabs()
    // Route-backed tabs: selecting a tab resets the stack to that sibling
    // (see TabbedPagerScaffold), and MainNavigation renders the top route —
    // a tab with SiblingPage() crossfade, or a detail/settings sub-route
    // pushed over it with no tab selected.
    //
    // Floating: the pill inset from the window edges and lifted over the page, so the feed
    // runs behind it instead of stopping at a band of window no page can reach.
    Box(Modifier.fillMaxSize()) {
        TabbedPagerScaffold(
            backStack = backStack,
            tabs = tabs,
            bottomBarPresentation = BottomBarPresentation.Floating,
        ) {
            MainNavigation(backStack) {
                siblingEntries(backStack, ypvm)
                detailEntries(backStack, ypvm)
                settingsEntries(backStack, ypvm)
                dialogEntries(backStack, ypvm)
            }
        }
        // The video in the corner: over every tab, under nothing. It only appears once this
        // process has played something, so an app that has never opened a video never binds the
        // session just to discover there is nothing in it.
        if (PlaybackHandoff.hasPlayed && backStack.backStack.none { it is Route.VideoPage }) {
            MiniPlayer(
                backStack = backStack,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = Spacing.lg,
                        bottom = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.lg,
                    ),
            )
        }
    }
}
