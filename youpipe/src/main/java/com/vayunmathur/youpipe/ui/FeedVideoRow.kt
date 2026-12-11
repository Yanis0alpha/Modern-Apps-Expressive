package com.vayunmathur.youpipe.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * One video in a feed, opening [openVideo].
 *
 * The home recommendation feed opts into a large-thumbnail Material card tile. Its [tileIndex]
 * and [tileCount] connect its edges into one vertical group; other lists keep the existing row
 * treatment unless [videoTile] is enabled.
 */
@Composable
fun FeedVideoRow(
    row: VideoRowState,
    openVideo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    titleSharedKey: Any? = null,
    overflowActions: List<Pair<String, () -> Unit>> = emptyList(),
    videoTile: Boolean = false,
    tileIndex: Int = 0,
    tileCount: Int = 1,
) {
    VideoRow(
        row = row,
        modifier = if (videoTile) modifier else modifier.invisibleClickable { openVideo(row.videoID) },
        overflowActions = overflowActions,
        titleSharedKey = titleSharedKey,
        vertical = true,
        videoTile = videoTile,
        tileIndex = tileIndex,
        tileCount = tileCount,
        onVideoClick = { openVideo(row.videoID) },
    )
}
