package com.vayunmathur.youpipe

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vayunmathur.youpipe.ui.FeedChrome
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.vayunmathur.library.ui.BottomBarPresentation
import com.vayunmathur.library.ui.LocalBottomBarClearance
import com.vayunmathur.library.ui.LocalPageBackdrop
import com.vayunmathur.youpipe.ui.ShapesBackdrop
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.TabbedPagerScaffold
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.library.util.MainNavigation
import com.vayunmathur.library.util.rememberNavBackStack
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.ui.MiniPlayer
import com.vayunmathur.youpipe.ui.VideoPage
import com.vayunmathur.youpipe.ui.VideoPageReveal
import com.vayunmathur.youpipe.ui.detailEntries
import com.vayunmathur.youpipe.ui.dialogEntries
import com.vayunmathur.youpipe.ui.navigationTabs
import com.vayunmathur.youpipe.ui.settingsEntries
import com.vayunmathur.youpipe.ui.siblingEntries

@Composable
fun Navigation(initialBackStack: List<Route>, ypvm: YouPipeViewModel) {
    val backStack = rememberNavBackStack(initialBackStack)
    val tabs = navigationTabs()
    // A video owns the window: while one is open the tabs step aside, so the picture and the
    // player's controls have the whole of it rather than stopping above a bar that would only
    // be a way out of something the user is in the middle of watching.
    //
    // It is drawn over the page it was opened from instead of in place of it. The feed stays
    // composed underneath - the same feed, still scrolled where it was - which is what makes the
    // video something you can watch folding back into a corner, rather than a screen that
    // appears and disappears over a blank window.
    val stack = backStack.backStack
    val videoRoute = stack.lastOrNull() as? Route.VideoPage
    // The short feed is watchtime, not browsing: like the full-screen player, it takes the window
    // the bar was reserving. A tab bar over a video is a band of the page spent on leaving the
    // thing the user just chose to watch, and the caption ends up floating above a strip with
    // nothing in it. Its own close button, and Back, are the way out.
    val shortsOnTop = stack.lastOrNull() is Route.Shorts
    // Every video at the top of the stack is drawn as the overlay; the page below them is what
    // the host renders. A dialog pushed over a video is a destination in its own right, so in
    // that case the video stays in the host's list and the dialog opens over it as it always did.
    val visibleStack = stack.dropLastWhile { it is Route.VideoPage }

    // A video is a route of its own, drawn over the page it was opened from, so the host's back
    // handler only ever sees the page below it - and at the root sees nothing left to pop, which
    // would make back leave the app mid-video. This handler covers the video, and any other
    // route the host is not showing; at the root it disables itself so back leaves as it should.
    BackHandler(enabled = stack.size > 1) { backStack.pop() }

    // The bar follows the feed down and back up. One value for both: the fraction the bar is
    // translated by, published so the corner player and the feed's buttons can descend into the
    // space it leaves instead of hanging where it used to be.
    val scrollBar = remember { Animatable(1f) }
    LaunchedEffect(FeedChrome.barHidden) {
        scrollBar.animateTo(
            targetValue = if (FeedChrome.barHidden) 0f else 1f,
            animationSpec = tween(durationMillis = 240),
        )
    }
    val barFraction: () -> Float = {
        val videoFraction = if (videoRoute != null) 1f - VideoPageReveal.progress else 1f
        minOf(videoFraction, scrollBar.value)
    }
    LaunchedEffect(scrollBar, videoRoute) {
        snapshotFlow { barFraction() }.collect { FeedChrome.barFraction = it }
    }
    // Route-backed tabs: selecting a tab resets the stack to that sibling
    // (see TabbedPagerScaffold), and MainNavigation renders the top route —
    // a tab with SiblingPage() crossfade, or a detail/settings sub-route
    // pushed over it with no tab selected.
    //
    // The pill is drawn over whatever page is on top, so every scaffold under it is told what to
    // leave at the bottom: pages that scroll clear the bar with padding, and their last row comes
    // out from under it instead of being buried. Expanded widths have a rail, not a pill, so they
    // leave nothing.
    val bottomBarClearance = if (isExpandedWidth() || shortsOnTop) {
        0.dp
    } else {
        BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.md
    }
    CompositionLocalProvider(
        LocalBottomBarClearance provides bottomBarClearance,
        // Every page is laid on the same few shapes: one ground for the app, drawn by the
        // scaffolds themselves so it sits under each page's content and scrolls with nothing.
        LocalPageBackdrop provides PageBackdropContent,
    ) {
        Box(Modifier.fillMaxSize()) {
            TabbedPagerScaffold(
                backStack = backStack,
                tabs = tabs,
                // Floating: the pill is inset from the window edges and lifted over the page, so
                // the feed runs behind it instead of stopping at a band of window no page can
                // reach.
                bottomBarPresentation = BottomBarPresentation.Floating,
                // The feed plays to the edge, with nothing under it.
                bottomBarVisible = !shortsOnTop,
                // The bar is not hidden while a video is open; it is pushed below the edge, and the
                // video's own movement brings it back up. One drag, two things moving.
                bottomBarFraction = barFraction,
            ) {
                MainNavigation(
                    backStack = backStack,
                    visibleBackStack = visibleStack,
                    overlay = {
                        if (videoRoute != null) {
                            VideoPage(backStack = backStack, ypvm = ypvm, videoID = videoRoute.videoID)
                        }
                    },
                ) {
                    siblingEntries(backStack, ypvm)
                    detailEntries(backStack, ypvm)
                    settingsEntries(backStack, ypvm)
                    dialogEntries(backStack, ypvm)
                }
            }
            // The video in the corner: over every tab, under nothing, and always composed so its
            // controller is already attached when the full screen folds away. It draws nothing until
            // there is a video to draw.
            MiniPlayer(
                backStack = backStack,
                ypvm = ypvm,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = Spacing.lg,
                        bottom = BottomNavBarHeight + BottomNavBarFloatingMargin + Spacing.lg,
                    )
                    // Down into the band the bar leaves behind when it hides, and back up with it.
                    .offset {
                        IntOffset(
                            x = 0,
                            y = ((1f - FeedChrome.barFraction) *
                                (BottomNavBarHeight + BottomNavBarFloatingMargin).toPx()).roundToInt(),
                        )
                    },
            )
        }
    }
}

/**
 * The app's ground, as the scaffolds take it.
 *
 * One instance for the life of the process: a lambda built during composition would be a new value
 * at every recomposition of the navigation, and every page on screen would be told its ground had
 * changed.
 */
private val PageBackdropContent: @Composable () -> Unit = { ShapesBackdrop() }
