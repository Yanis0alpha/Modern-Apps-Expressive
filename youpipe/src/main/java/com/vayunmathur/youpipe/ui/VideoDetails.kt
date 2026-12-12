package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.LinearProgressIndicator
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.IconDelete
import com.vayunmathur.library.ui.IconDownload
import com.vayunmathur.library.ui.IconSave
import com.vayunmathur.library.ui.IconShare
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.library.util.sharedText
import com.vayunmathur.youpipe.platform.VideoDetailActions
import com.vayunmathur.youpipe.platform.VideoDetailUiState

/** The logo tile, and so the height the whole identity group shares. */
private val IdentityLogoSize = 88.dp
private val IdentityAvatarSize = 52.dp
/**
 * The two right-hand pieces, as weights of the logo's height rather than fixed heights: the title
 * takes two lines' worth, the byline the rest, and however the text grows the pair still adds up
 * to exactly the logo's tile.
 */
private const val IdentityTitleWeight = 56f
private const val IdentityBylineWeight = 30f
/** The group's corners: 24 on the outside, 4 on every edge that faces a neighbour. */
private val IdentityCorner = 24.dp
private val IdentitySeam = 4.dp

private val LogoShape = RoundedCornerShape(
    topStart = IdentityCorner,
    bottomStart = IdentityCorner,
    topEnd = IdentitySeam,
    bottomEnd = IdentitySeam,
)
private val TitleShape = RoundedCornerShape(
    topStart = IdentitySeam,
    bottomStart = IdentitySeam,
    topEnd = IdentityCorner,
    bottomEnd = IdentitySeam,
)
private val BylineShape = RoundedCornerShape(
    topStart = IdentitySeam,
    bottomStart = IdentitySeam,
    topEnd = IdentitySeam,
    bottomEnd = IdentityCorner,
)

/**
 * What the video is: its channel, its title, and the line that carries the rest.
 *
 * Laid out as two connected groups rather than three loose lines - the logo's tile on the left,
 * and the title sitting on the byline on the right, the same height as the logo so the pieces
 * read as one block. The logo keeps the only tap: it opens the channel.
 */
@Composable
fun VideoDetails(
    state: VideoDetailUiState,
    actions: VideoDetailActions,
    titleSharedKey: Any? = null,
) {
    Column {
        Row(
            // Off the top edge of the video: the group hangs a little, so the logo's tile does
            // not look welded to the picture above it.
            modifier = Modifier.fillMaxWidth()
                .padding(top = Spacing.md, bottom = Spacing.xs)
                .padding(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(StackedTileGap),
        ) {
            ChannelLogoTile(state = state, onOpenChannel = actions::openChannel)
            Column(
                modifier = Modifier.weight(1f).height(IdentityLogoSize),
                verticalArrangement = Arrangement.spacedBy(StackedTileGap),
            ) {
                IdentityTile(shape = TitleShape, modifier = Modifier.weight(IdentityTitleWeight)) {
                    Text(
                        state.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (titleSharedKey == null) {
                            Modifier
                        } else {
                            Modifier.sharedText(titleSharedKey)
                        },
                    )
                }
                IdentityTile(shape = BylineShape, modifier = Modifier.weight(IdentityBylineWeight)) {
                    Text(
                        state.byline,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { actions.share() }) {
                IconShare()
            }
            IconButton(onClick = { actions.addToPlaylist() }) {
                IconSave()
            }
            val downloadProgress = state.downloadProgress
            if (downloadProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.width(64.dp)
                )
                Text("${(downloadProgress * 100).toInt()}%")
                IconButton(onClick = { actions.cancelDownload() }) {
                    IconClose()
                }
            } else if (!state.downloaded) {
                IconButton(onClick = { actions.openDownloadOptions() }) {
                    IconDownload()
                }
            } else {
                IconButton(onClick = { actions.deleteDownload() }) {
                    IconDelete(tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * The channel's tile: a square the height of the whole group, holding the avatar rounded inside
 * it. The tap is the one the avatar always had - it opens the channel.
 */
@Composable
private fun ChannelLogoTile(state: VideoDetailUiState, onOpenChannel: () -> Unit) {
    Surface(
        onClick = onOpenChannel,
        modifier = Modifier.size(IdentityLogoSize),
        shape = LogoShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // The block behind the avatar is the placeholder while it loads, and the whole of
            // it in a preview, where there is no network to load it from.
            Box(
                Modifier.size(IdentityAvatarSize)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (state.authorThumbnailURL.isNotEmpty()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(state.authorThumbnailURL)
                            .memoryCacheKey("author-thumb-${state.authorURL}")
                            .build(),
                        contentDescription = null,
                        Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

/** One piece of the group: a tone, a shape, and the text that sits in it. */
@Composable
private fun IdentityTile(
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
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            content()
        }
    }
}
