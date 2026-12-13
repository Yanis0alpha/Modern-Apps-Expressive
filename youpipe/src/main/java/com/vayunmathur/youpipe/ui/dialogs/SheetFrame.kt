package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface

/** The radius of a sheet's top edge, at the size the app uses for its larger surfaces. */
private val SheetCorner: Dp = 28.dp

/** The pill of a drag handle: wide enough to read as one, thin enough to look like a grab. */
private val GrabberWidth: Dp = 32.dp
private val GrabberHeight: Dp = 4.dp

/**
 * The app's sheet: a panel on the bottom edge, over a scrim that dims and dismisses.
 *
 * Every one-line question this app asks - name a playlist, choose playlists, confirm something -
 * asks it this way, because a small dialog floating in the middle of a phone screen is the one
 * piece of the old language the app still had in it. The panel brings the rest of the language
 * with it: the grab handle that says where it came from, the large container tone rather than the
 * window tone, the app's own corners, and full-width controls.
 *
 * [content] is the inside of the panel, already padded and already below the handle, so a caller
 * writes the question and nothing else. The keyboard lifts the whole sheet by [imePadding] rather
 * than the sheet growing a dead band behind its button.
 */
@Composable
internal fun SheetFrame(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    // The backdrop dims and dismisses; the sheet itself must not pass its taps
                    // through to it, or a tap on the panel would close the panel.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .padding(bottom = Spacing.xl),
                ) {
                    Grabber()
                    Spacer(Modifier.height(Spacing.lg))
                    content()
                }
            }
        }
    }
}

/** The handle that says the panel comes from the bottom edge and can go back to it. */
@Composable
private fun Grabber() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = GrabberWidth, height = GrabberHeight)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
        )
    }
}
