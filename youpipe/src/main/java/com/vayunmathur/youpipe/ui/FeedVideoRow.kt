package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * One video in a feed, opening [openVideo].
 *
 * The home recommendation feed enables [buttonGroup] so the thumbnail and details form a
 * connected vertical pair of Material 3 buttons. Other lists keep the original row treatment.
 */
@Composable
fun FeedVideoRow(
    row: VideoRowState,
    openVideo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    titleSharedKey: Any? = null,
    overflowActions: List<Pair<String, () -> Unit>> = emptyList(),
    buttonGroup: Boolean = false,
) {
    VideoRow(
        row = row,
        modifier = if (buttonGroup) modifier else modifier.invisibleClickable { openVideo(row.videoID) },
        overflowActions = overflowActions,
        titleSharedKey = titleSharedKey,
        vertical = true,
        buttonGroup = buttonGroup,
        onVideoClick = { openVideo(row.videoID) },
    )
}
