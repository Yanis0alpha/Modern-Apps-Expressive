package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.IconPause
import com.vayunmathur.library.ui.IconPlay
import com.vayunmathur.library.ui.IconSkipNext
import com.vayunmathur.library.ui.IconSkipPrevious

/** How tall the strip of controls is: a finger's target, and no more of the picture than that. */
private val ControlsHeight = 34.dp

/** The size of the glyphs inside it. */
private val ControlsGlyph = 17.dp

/**
 * The little window's controls, always there: play or pause on the left, the videos either side of
 * this one, and close on the right.
 *
 * They used to arrive on a tap and leave again a few seconds later, which made the window look
 * like a picture rather than like something you can act on - and made the window's own state
 * (playing? what next?) something you had to ask for. A small window with its controls on it
 * answers all of that at a glance, and a tap on the picture is free to be what a tap on a picture
 * means everywhere else.
 *
 * The strip is a scrim rather than a bar: it fades into the picture from below, so the window
 * keeps the picture's own shape - which is also what lets the full screen fold into it and land
 * on exactly the same rectangle.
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
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ControlsHeight)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.35f),
                        1f to Color.Black.copy(alpha = 0.72f),
                    )
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlCell(enabled = true, onClick = onPlayPause) {
                if (playing) {
                    IconPause(Modifier.size(ControlsGlyph), tint = Color.White)
                } else {
                    IconPlay(Modifier.size(ControlsGlyph), tint = Color.White)
                }
            }
            ControlCell(enabled = canGoPrevious, onClick = onPrevious) {
                IconSkipPrevious(
                    Modifier.size(ControlsGlyph).alpha(if (canGoPrevious) 1f else DisabledAlpha),
                    tint = Color.White,
                )
            }
            ControlCell(enabled = canGoNext, onClick = onNext) {
                IconSkipNext(
                    Modifier.size(ControlsGlyph).alpha(if (canGoNext) 1f else DisabledAlpha),
                    tint = Color.White,
                )
            }
            ControlCell(enabled = true, onClick = onClose) {
                IconClose(Modifier.size(ControlsGlyph), tint = Color.White)
            }
        }
    }
}

/** One button's share of the strip: an equal quarter, whatever shape the window is. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ControlCell(
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}

/** How faint a control is while it has nothing to do. */
private const val DisabledAlpha = 0.35f
