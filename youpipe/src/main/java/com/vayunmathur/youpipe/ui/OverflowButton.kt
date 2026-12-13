package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconMoreVert
import com.vayunmathur.youpipe.ui.dialogs.OverflowSheet

/**
 * The three dots, and what they open: [OverflowSheet].
 *
 * The button is unchanged - it is the one thing about the old menu that belonged here - but what
 * it opens is the app's sheet rather than a drop-down. One place instead of two, so the feed, the
 * grid and the search results cannot drift apart on what "more" looks like.
 *
 * [title] is what the sheet says it is about. Pass the video's name; the caller has it and this
 * does not, and a sheet of verbs with no noun is how a menu ends up feeling anonymous.
 */
@Composable
internal fun OverflowButton(actions: List<Pair<String, () -> Unit>>, title: String?) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        IconMoreVert()
    }
    if (open) {
        OverflowSheet(
            title = title,
            actions = actions,
            onDismiss = { open = false },
        )
    }
}
