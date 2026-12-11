package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.DropdownMenu
import com.vayunmathur.library.ui.DropdownMenuItem
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconMoreVert
import com.vayunmathur.library.ui.ListItem
import com.vayunmathur.library.ui.ListItemDefaults
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.sharedText
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.network.decodeHtml
import com.vayunmathur.youpipe.platform.VideoRowState

/**
 * Fraction watched for a resume bar, in `[0f, 1f]`.
 *
 * [progressMs] is a persisted watch position in milliseconds
 * (`HistoryVideo.progress`, written from the player's millisecond playhead);
 * [durationSeconds] is a [VideoInfo] duration in seconds. Dividing the former
 * by the latter without converting pins the bar full after about a second of
 * watching, which is how the phone rows behaved before this helper (the TV
 * rows already converted). Unknown/live durations and non-positive progress
 * show no bar; over-long positions clamp to complete.
 */
fun watchedPercent(progressMs: Long, durationSeconds: Long): Float {
    if (progressMs <= 0L || durationSeconds <= 0L) return 0f
    return (progressMs / 1_000.0 / durationSeconds).toFloat().coerceIn(0f, 1f)
}

/**
 * Resolve [videoInfo] into the display state [VideoRow] draws.
 *
 * Deliberately not a `@Composable`: the two counts it formats need a Context, not a
 * composition, and a screen that maps a whole list at once should not have to do it inside
 * a composable loop.
 */
fun videoRowState(
    context: android.content.Context,
    videoInfo: VideoInfo,
    showAuthor: Boolean,
    reason: String? = null,
    percentWatched: Float = 0f,
    deArrowTitle: String? = null,
    deArrowThumbnailURL: String? = null,
): VideoRowState = VideoRowState(
    videoID = videoInfo.videoID,
    title = (deArrowTitle ?: videoInfo.name).decodeHtml(),
    thumbnailURL = deArrowThumbnailURL ?: videoInfo.thumbnailURL,
    author = videoInfo.author.decodeHtml().takeIf { showAuthor },
    stats = if (videoInfo.isPaid || videoInfo.views < 0) {
        context.getString(
            R.string.video_stat_paid_format,
            uploadTimeAgo(context, videoInfo.uploadDate),
        )
    } else {
        context.getString(
            R.string.video_stat_format,
            countString(context, videoInfo.views),
            uploadTimeAgo(context, videoInfo.uploadDate),
        )
    },
    reason = reason,
    channelKey = videoInfo.author.lowercase(),
    // The thumbnail bar weights its two segments by this fraction and by
    // `1f - this`; an out-of-range caller value would pin or invert it.
    percentWatched = percentWatched.coerceIn(0f, 1f),
    deArrowThumbnail = deArrowThumbnailURL != null,
)

/**
 * One video row: thumbnail with a resume bar on the left, title and stats on the right.
 *
 * Stateless — every value it draws is already a string, which is what lets the store listing
 * previews render it. Standard rows receive their click target through [modifier]; the home feed's
 * [videoTile] mode splits the large thumbnail and its title/metadata into joined vertical buttons.
 *
 * Set [vertical] on expanded widths to stack the text under the thumbnail for grid cells
 * instead of beside it (see [FeedVideoRow]).
 */
@Composable
fun VideoRow(
    row: VideoRowState,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = null,
    overflowActions: List<Pair<String, () -> Unit>> = emptyList(),
    /**
     * Morphs this row's title into the title on the video screen. Passed in per call site rather
     * than derived from [row] here, because a row is drawn by eight of them: the home feed and the
     * search overlay are on screen together, and the tab pager has two feeds composed mid-swipe, so
     * keying every row would put the same video under one key twice with no single origin to travel
     * from. Null on any list that shares a composition with another keyed one.
     */
    titleSharedKey: Any? = null,
    vertical: Boolean = false,
    /** Render as a large-thumbnail card tile; requires [onVideoClick]. */
    videoTile: Boolean = false,
    /** This tile's position in its vertical group, starting at zero. */
    tileIndex: Int = 0,
    /** Number of tiles in the vertical group. */
    tileCount: Int = 1,
    /** Click action for [videoTile] mode. */
    onVideoClick: (() -> Unit)? = null,
) {
    val effectiveTrailing: (@Composable () -> Unit)? = when {
        overflowActions.isNotEmpty() -> {
            { VideoOverflowMenu(overflowActions) }
        }
        else -> trailingContent
    }

    if (videoTile) {
        VideoTileButtonGroup(
            row = row,
            modifier = modifier,
            onVideoClick = requireNotNull(onVideoClick) { "onVideoClick is required for videoTile" },
            trailingContent = effectiveTrailing,
            titleSharedKey = titleSharedKey,
            tileIndex = tileIndex,
            tileCount = tileCount,
        )
        return
    }

    if (vertical) {
        Column(modifier) {
            VideoThumbnail(
                row = row,
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            )
            ListItem(
                modifier = Modifier,
                overlineContent = {},
                supportingContent = { VideoSupportingText(row) },
                trailingContent = effectiveTrailing?.let { { it() } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = if (titleSharedKey == null) Modifier else Modifier.sharedText(titleSharedKey),
                )
            }
        }
        return
    }

    Row(modifier) {
        Box(Modifier.weight(1f)) {
            VideoThumbnail(
                row = row,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
            )
        }
        Box(Modifier.weight(1.5f)) {
            ListItem(
                modifier = Modifier,
                overlineContent = {},
                supportingContent = { VideoSupportingText(row) },
                trailingContent = effectiveTrailing?.let { { it() } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = if (titleSharedKey == null) Modifier else Modifier.sharedText(titleSharedKey),
                )
            }
        }
    }
}

/** A video tile split into two connected buttons using the M3 Expressive S-size joins. */
@Composable
private fun VideoTileButtonGroup(
    row: VideoRowState,
    modifier: Modifier,
    onVideoClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)?,
    titleSharedKey: Any?,
    tileIndex: Int,
    tileCount: Int,
) {
    // The reference ButtonGroup uses a 40dp S button, whose fully-round outer corners are 20dp.
    // Keep that visual radius while letting the thumbnail itself retain its large 16:9 size.
    val outerCorner = CornerSize(20.dp)
    val flatCorner = CornerSize(0.dp)
    val joinedCorner = CornerSize(8.dp)
    val firstTile = tileIndex == 0
    val lastTile = tileIndex == tileCount - 1
    val thumbnailShape = RoundedCornerShape(
        topStart = if (firstTile) outerCorner else flatCorner,
        topEnd = if (firstTile) outerCorner else flatCorner,
        bottomEnd = joinedCorner,
        bottomStart = joinedCorner,
    )
    val detailsShape = RoundedCornerShape(
        topStart = joinedCorner,
        topEnd = joinedCorner,
        bottomEnd = if (lastTile) outerCorner else flatCorner,
        bottomStart = if (lastTile) outerCorner else flatCorner,
    )
    val containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f)
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        if (tileIndex > 0) VideoTileDivider()
        Surface(
            onClick = onVideoClick,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = row.title },
            shape = thumbnailShape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 1.dp,
        ) {
            VideoThumbnail(row, Modifier.fillMaxWidth(), shape = RectangleShape)
        }
        Spacer(Modifier.fillMaxWidth().height(2.dp))
        Surface(
            onClick = onVideoClick,
            modifier = Modifier.fillMaxWidth(),
            shape = detailsShape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 1.dp,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        row.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (titleSharedKey == null) Modifier else Modifier.sharedText(titleSharedKey),
                    )
                    VideoSupportingText(row)
                }
                trailingContent?.let { it() }
            }
        }
    }
}

@Composable
private fun VideoTileDivider() {
    Box(
        Modifier.fillMaxWidth().height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    )
}

/** The thumbnail block [VideoRow] draws, with the resume bar across its bottom edge. */
@Composable
private fun VideoThumbnail(
    row: VideoRowState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    Box(modifier.clip(shape)) {
        // Block behind the thumbnail: what the row shows while the image is still in
        // flight, and all a preview can show at all — Layoutlib has no network.
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        if (row.thumbnailURL.isNotEmpty()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(row.thumbnailURL)
                    .memoryCacheKey("video-thumb-${row.videoID}-${if (row.deArrowThumbnail) "da" else "yt"}")
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                contentScale = ContentScale.Crop,
            )
        }
        Row(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)),
        ) {
            if (row.percentWatched > 0f) {
                Surface(
                    Modifier.weight(row.percentWatched).height(6.dp),
                    color = Color.Red.copy(alpha = 0.6f),
                ) {}
            }
            if (row.percentWatched < 1f) {
                Surface(
                    Modifier.weight(1f - row.percentWatched).height(6.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                ) {}
            }
        }
    }
}

/** The author/stats/reason lines under [VideoRow]'s title. */
@Composable
private fun VideoSupportingText(row: VideoRowState) {
    Column {
        val author = row.author
        if(author != null) {
            Text(author, style = MaterialTheme.typography.bodySmall)
        }
        Text(row.stats, style = MaterialTheme.typography.bodySmall)
        val reason = row.reason
        if (reason != null) {
            Text(
                stringResource(R.string.recommendation_reason, reason),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun VideoOverflowMenu(actions: List<Pair<String, () -> Unit>>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            IconMoreVert()
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { (label, onClick) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onClick()
                    },
                )
            }
        }
    }
}
