@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.vayunmathur.library.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest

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
 * How the page answers the finger is [LocalRefreshMode]: [RefreshMode.Follow]
 * takes the whole page with the pull, [RefreshMode.Elastic] leaves its top edge
 * where it is and gives only in its own height.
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
    val mode = LocalRefreshMode.current
    // The bounce at the end of an elastic pull: how far past its own height the page goes when it
    // comes back. Zero while the finger is down, so it only ever colours the return.
    val recoil = remember { Animatable(0f) }
    if (mode == RefreshMode.Elastic) {
        ElasticReturn(state = state, recoil = recoil)
    }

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
        Box(
            Modifier.graphicsLayer {
                val pull = if (isRefreshing) 0f else state.distanceFraction
                transformOrigin = TransformOrigin(0.5f, 0f)
                when (mode) {
                    RefreshMode.Follow -> {
                        // The page follows the finger a little as it pulls, and returns when it
                        // lets go: the same give a stack of cards has, so the gesture reads as
                        // moving what is under it rather than as drawing something above it.
                        translationY = pull * PullFollow.toPx()
                        scaleY = 1f + pull * PullFollowStretch
                    }

                    RefreshMode.Elastic -> {
                        // The top edge never leaves the top of the window: the page is only given
                        // in its own height, stretched down from under the thumb, and it comes
                        // back through its rest height - [recoil] is that overshoot - so the end
                        // of the gesture is something the eye sees.
                        translationY = 0f
                        scaleY = 1f + pull * PullElasticStretch + recoil.value
                    }
                }
            }
        ) {
            // The app's ground first, then the page on it: a backdrop is behind what the screen
            // draws, never on top of it, and it is drawn inside the scaffold so a page that
            // paints its own ground covers it entirely rather than being half-decorated.
            Box(Modifier.fillMaxSize()) {
                LocalPageBackdrop.current?.invoke()
                content(padding.withBottomBarClearance())
            }
        }
    }
}

/**
 * Watches the pull and answers its end with a bounce.
 *
 * The stretch itself is drawn straight from [PullToRefreshState.distanceFraction], so while the
 * finger is down the page is exactly under it — nothing is interpolated and nothing lags. What the
 * raw fraction cannot do is end a gesture: it decays to zero and the page simply stops being
 * stretched, which on a page whose top edge never moved is hard to read as a spring. So when the
 * fraction falls back through zero after a pull, the page is dipped just under its own height
 * ([RecoilDip]) and released into a spring, which overshoots upward and settles: the same give a
 * stretched band has when it is let go, in one movement that costs nothing while dragging.
 */
@Composable
private fun ElasticReturn(
    state: PullToRefreshState,
    recoil: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(state) {
        // A pull that reached for the page at all is owed an answer when it ends; one that never
        // moved it is not.
        var pulled = false
        snapshotFlow { state.distanceFraction }.collectLatest { fraction ->
            if (fraction > ReturnThreshold) {
                pulled = true
                recoil.snapTo(0f)
            } else if (pulled) {
                pulled = false
                recoil.snapTo(RecoilDip)
                recoil.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.42f,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
        }
    }
}

/** How far the page itself travels at a full pull, in the follow mode. */
private val PullFollow = 48.dp

/** How much of itself the page gains in height at a full pull, in the follow mode. */
private const val PullFollowStretch = 0.06f

/**
 * How much of itself the page gains in height at a full pull, in the elastic mode: more than the
 * follow mode, because nothing else moves — the stretch is the whole answer to the finger.
 */
private const val PullElasticStretch = 0.1f

/** Below this the pull is not pulling anything: the fraction is on its way back to rest. */
private const val ReturnThreshold = 0.02f

/** How far under its own height the page dips as it comes back, before the spring settles it. */
private const val RecoilDip = -0.025f
