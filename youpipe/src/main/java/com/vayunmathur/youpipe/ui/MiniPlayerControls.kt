package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconFullscreen
import com.vayunmathur.library.ui.IconPause
import com.vayunmathur.library.ui.IconPlay
import com.vayunmathur.library.ui.IconSkipNext
import com.vayunmathur.library.ui.IconSkipPrevious

/**
 * The corner's controls, shown by tapping it: the video before, play/pause, the video after, and
 * the full screen.
 *
 * Four cells over the picture rather than a bar under it - a bar would make the corner taller than
 * its video. Each cell takes an equal share of the width, so the same row fits a wide landscape
 * corner and a narrow vertical one without measuring anything.
 *
 * The buttons are deliberately quiet when they cannot do anything: there is no video before the
 * first one of a session, and no related video for a last one.
 */
@Suppress("LongParameterList")
@Composable
internal fun MiniPlayerControls(
    playing: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(enabled = canGoPrevious, onClick = onPrevious),
            contentAlignment = Alignment.Center,
        ) {
            IconSkipPrevious(
                Modifier.size(16.dp).alpha(if (canGoPrevious) 1f else DisabledAlpha),
                tint = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            if (playing) {
                IconPause(Modifier.size(16.dp), tint = Color.White)
            } else {
                IconPlay(Modifier.size(16.dp), tint = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(enabled = canGoNext, onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            IconSkipNext(
                Modifier.size(16.dp).alpha(if (canGoNext) 1f else DisabledAlpha),
                tint = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center,
        ) {
            IconFullscreen(Modifier.size(16.dp), tint = Color.White)
        }
    }
}

/** How faint a control is while it has nothing to do. */
private const val DisabledAlpha = 0.35f
