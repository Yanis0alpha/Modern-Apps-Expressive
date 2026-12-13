package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.rememberModalBottomSheetState

/**
 * The app's sheet: the panel the group sheet and the folder sheet already come up in.
 *
 * It is a real modal sheet rather than a dialog dressed as one, and that is the whole point: it
 * slides up from the edge instead of appearing, the handle drags it back down and lets go of it
 * with the velocity it was thrown with, the scrim behind it fades, and back closes it. A panel
 * drawn inside a full-screen [androidx.compose.ui.window.Dialog] has none of that, because a
 * dialog has no state to drag.
 *
 * [skipPartiallyExpanded] keeps it out of the half-way stop: these sheets are one answer tall, and
 * a height they could rest at in between would only be a place to get stuck.
 *
 * [content] receives the inside of the panel with the app's margins and the keyboard already
 * accounted for - the sheet lifts above the IME rather than the IME covering its button.
 */
@Composable
internal fun SheetFrame(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
        ) {
            content()
        }
    }
}
