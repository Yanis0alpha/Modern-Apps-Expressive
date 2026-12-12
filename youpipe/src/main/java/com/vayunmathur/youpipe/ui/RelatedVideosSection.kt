package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.adaptiveGridCells
import com.vayunmathur.library.ui.invisibleClickable
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.youpipe.platform.VideoRowState

/** The capture beside a related video: 16:9 exactly, so the picture is neither cropped nor boxed. */
private val RelatedThumbWidth = 160.dp
private val RelatedCardHeight = 90.dp
/** The two pieces of text beside it, as weights of that height. */
private const val RELATED_TITLE_WEIGHT = 50f
private const val RELATED_INFO_WEIGHT = 38f

private const val RELATED_CORNER = 24
private const val RELATED_SEAM = 4

private val RelatedThumbShape = RoundedCornerShape(
    topStart = RELATED_CORNER.dp,
    bottomStart = RELATED_CORNER.dp,
    topEnd = RELATED_SEAM.dp,
    bottomEnd = RELATED_SEAM.dp,
)
private val RelatedTitleShape = RoundedCornerShape(
    topStart = RELATED_SEAM.dp,
    bottomStart = RELATED_SEAM.dp,
    topEnd = RELATED_CORNER.dp,
    bottomEnd = RELATED_SEAM.dp,
)
private val RelatedInfoShape = RoundedCornerShape(
    topStart = RELATED_SEAM.dp,
    bottomStart = RELATED_SEAM.dp,
    topEnd = RELATED_SEAM.dp,
    bottomEnd = RELATED_CORNER.dp,
)

/**
 * The videos YouTube puts under this one: one row per video, the capture on the left and two
 * tiles beside it - the title above, the channel and the counts below - the pair adding up to the
 * capture's height, the same block the video's own identity is built from.
 *
 * On an expanded window the pane is wide enough to lay the same state out as cards in a grid
 * instead of a column of rows, so that path keeps its own layout.
 */
@Composable
fun RelatedVideosSection(relatedVideos: List<VideoRowState>, onOpenVideo: (Long) -> Unit) {
    if (isExpandedWidth()) {
        // The side-by-side pane is narrow, but on a very wide window it still fits two
        // stacked cards across — so this also adapts rather than fixing one column.
        LazyVerticalGrid(
            columns = adaptiveGridCells(280.dp),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(relatedVideos, { it.videoID }) { row ->
                VideoRow(
                    row = row,
                    modifier = Modifier.invisibleClickable { onOpenVideo(row.videoID) },
                    vertical = true,
                )
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(relatedVideos, { it.videoID }) { row ->
            RelatedVideoCard(row = row, onOpen = { onOpenVideo(row.videoID) })
        }
    }
}

/**
 * One related video as a connected group: the capture's tile, then the title's tile over the
 * info's tile. The whole row is the tap, as it was when it was a plain list row.
 */
@Composable
private fun RelatedVideoCard(row: VideoRowState, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RelatedCardHeight)
            .invisibleClickable(onOpen),
        horizontalArrangement = Arrangement.spacedBy(StackedTileGap),
    ) {
        Surface(shape = RelatedThumbShape, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
            Box(Modifier.width(RelatedThumbWidth).fillMaxHeight()) {
                // Block behind the capture: what the row shows while the image is still in
                // flight, and all a preview can show at all — Layoutlib has no network.
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                if (row.thumbnailURL.isNotEmpty()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(row.thumbnailURL)
                            .memoryCacheKey(
                                "video-thumb-${row.videoID}-${if (row.deArrowThumbnail) "da" else "yt"}"
                            )
                            .build(),
                        contentDescription = null,
                        Modifier.fillMaxSize(),
                    )
                }
                if (row.percentWatched > 0f) {
                    Box(
                        Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color.Black.copy(alpha = 0.8f))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(row.percentWatched)
                                .fillMaxHeight()
                                .background(Color.Red.copy(alpha = 0.9f))
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(StackedTileGap),
        ) {
            RelatedTextTile(shape = RelatedTitleShape, modifier = Modifier.weight(RELATED_TITLE_WEIGHT)) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            RelatedTextTile(shape = RelatedInfoShape, modifier = Modifier.weight(RELATED_INFO_WEIGHT)) {
                Column {
                    val author = row.author
                    if (author != null) {
                        Text(
                            author,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        row.stats,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** One tile of the pair: a tone, a shape, and the text that sits in it. */
@Composable
private fun RelatedTextTile(
    shape: Shape,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box(
            Modifier.fillMaxSize()
                .padding(start = Spacing.md, end = Spacing.sm)
                .padding(vertical = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
        }
    }
}
