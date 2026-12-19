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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.IconPause
import com.vayunmathur.library.ui.IconPlay

/** How tall the strip of controls is: a finger's target, and no more of the picture than that. */
private val ControlsHeight = 48.dp

/** The size of the glyphs inside it: two buttons split the window, so each can be a real target. */
private val ControlsGlyph = 22.dp

/**
 * The little window's controls, always there: play or pause on the left, close on the right.
 *
 * Two, not four. The window can be pinched down to 96 dp, and four equal cells in that width left
 * every glyph small enough to miss and the row crowded enough to look like a toolbar; the two that
 * matter - is it playing, and make it go away - now get half the window each. The videos either
 * side of this one are still reachable the way they always were: from the page, and from the feed.
 *
 * They used to arrive on a tap and leave again a few seconds later, which made the window look
 * like a picture rather than like something you can act on - and made the window's own state
 * something you had to ask for. A small window with its controls on it answers that at a glance.
 *
 * The strip is a scrim rather than a bar: it fades into the picture from below, so the window
 * keeps the picture's own shape - which is also what lets the full screen fold into it and land
 * on exactly the same rectangle.
 */
@Composable
internal fun MiniPlayerControls(
    playing: Boolean,
    onPlayPause: () -> Unit,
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
            ControlCell(onClick = onPlayPause) {
                if (playing) {
                    IconPause(Modifier.size(ControlsGlyph), tint = Color.White)
                } else {
                    IconPlay(Modifier.size(ControlsGlyph), tint = Color.White)
                }
            }
            ControlCell(onClick = onClose) {
                IconClose(Modifier.size(ControlsGlyph), tint = Color.White)
            }
        }
    }
}

/** One button's share of the strip: half of it, whatever shape the window is. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ControlCell(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}
