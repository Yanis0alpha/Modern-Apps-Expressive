package com.vayunmathur.youpipe.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** How far the pull indicator travels out of the top edge as the gesture fills up. */
private val PullIndicatorTravel = 28.dp

/** How small it starts, before the pull has any weight behind it. */
private const val PullIndicatorMinScale = 0.55f

/**
 * The feed's pull-to-refresh, drawn as the app's own morphing indicator rather than as the
 * Material container and arrow.
 *
 * It grows and fades in with [PullToRefreshState.distanceFraction] — the pull's own progress,
 * 0 at rest and 1 once the gesture has gone as far as it can — and slides down out of the top
 * edge by the same amount, so the shape arrives with the pull instead of popping in after it.
 * While the refresh runs it stays at full size at rest, which is where the morph keeps turning
 * over until the new rows land.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MorphPullIndicator(state: PullToRefreshState, isRefreshing: Boolean) {
    val shown = if (isRefreshing) 1f else state.distanceFraction.coerceIn(0f, 1f)
    if (shown <= 0f) return
    MorphLoading(
        modifier = Modifier.graphicsLayer {
            alpha = shown
            val scale = PullIndicatorMinScale + (1f - PullIndicatorMinScale) * shown
            scaleX = scale
            scaleY = scale
            translationY = shown * PullIndicatorTravel.toPx()
        },
        size = 44.dp,
    )
}
