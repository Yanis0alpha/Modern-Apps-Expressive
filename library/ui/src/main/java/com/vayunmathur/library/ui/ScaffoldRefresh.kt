@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.vayunmathur.library.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * The scaffold-owned refresh surface: a Material 3 pull-to-refresh box around
 * scaffold content.
 *
 * While [isRefreshing] is true — whether the refresh was started by a pull
 * gesture or programmatically by the model — the pull-to-refresh indicator
 * shows at the top of the content area and the content stays composed under
 * it. This is pull-to-refresh semantics, not content replacement: a screen
 * that is refreshing keeps its rows on screen, and a first load simply shows
 * the indicator over whatever (usually empty) content area the screen
 * composes. Call sites keep first-load empty states from flashing by gating
 * their empty branch on a `hasLoaded` flag, not by asking the scaffold to
 * hide the content.
 *
 * The gesture is only wired when [refreshEnabled] is true and [onRefresh] is
 * non-null; in every other case the box still reflects a programmatic
 * [isRefreshing] with the same top indicator, it just cannot be pulled.
 * The box is composed unconditionally with only its `enabled` flag changing,
 * so toggling the gesture (or a refresh callback arriving) never restarts
 * the content and loses its remembered state.
 *
 * [padding] is the scaffold's content padding: it is forwarded to [content]
 * untouched (screens keep owning how they apply it) and only its top inset
 * is used here, to drop the indicator below the top bar.
 */
@Composable
internal fun ScaffoldRefreshBox(
    isRefreshing: Boolean,
    onRefresh: (() -> Unit)?,
    refreshEnabled: Boolean,
    padding: PaddingValues,
    /**
     * What the pull draws, when the default container-and-arrow is not what the app is made of.
     * The pull's own movement is [PullToRefreshState.distanceFraction]: 0 at rest, 1 when the
     * gesture has gone as far as it can.
     */
    indicator: (@Composable (PullToRefreshState) -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val state = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh ?: {},
        modifier = Modifier.fillMaxSize(),
        state = state,
        enabled = refreshEnabled && onRefresh != null,
        indicator = {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = padding.calculateTopPadding()),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (indicator != null) {
                    indicator(state)
                } else {
                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.LoadingIndicator(
                        state = state,
                        isRefreshing = isRefreshing,
                    )
                }
            }
        },
    ) {
        // The page follows the finger a little as it pulls, and returns when it lets go: the
        // same give a stack of cards has, so the gesture reads as moving what is under it rather
        // than as drawing something above it.
        Box(
            Modifier.graphicsLayer {
                val pull = if (isRefreshing) 0f else state.distanceFraction
                translationY = pull * PullFollow.toPx()
                // And it stretches as it is pulled: the page keeps its top edge and gives
                // downward from there, so what is under the finger is the page itself being
                // stretched rather than a gap opening above a page that stood still. The same
                // fraction drives both, so they cannot disagree on the way back.
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleY = 1f + pull * PullStretch
            }
        ) {
            content(padding.withBottomBarClearance())
        }
    }
}

/** How far the page itself travels at a full pull. */
private val PullFollow = 48.dp

/** How much of itself the page gains in height at a full pull: the elastic in the gesture. */
private const val PullStretch = 0.06f
