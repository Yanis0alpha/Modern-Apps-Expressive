package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.OutlinedButton
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.sharedContainer
import com.vayunmathur.library.util.sharedContent
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.network.decodeHtml

/** Big enough to be the channel's face, small enough to leave the name its room. */
private val HeroAvatarSize = 64.dp

/** The card's corners, in the language the tiles and sheets already speak. */
private val HeroShape = RoundedCornerShape(Spacing.xl)

/** The action's corners: a stadium, because the card has the squareness. */
private val HeroButtonShape = RoundedCornerShape(percent = 50)

/**
 * A channel as one card: its face, its name, what is known about it, and the one thing you can do
 * about it.
 *
 * This is the far end of the morph that starts at a subscription row, so it is keyed on the
 * container rather than on the avatar alone - an avatar gliding out of a row while the name beside
 * it cuts reads worse than no morph at all. The avatar is nested inside so its pixels keep their
 * identity across the size change: 24dp in the row, [HeroAvatarSize] here.
 *
 * The facts are the ones the channel page knows - subscribers, videos - and only the ones it
 * actually knows: an unknown count is left out rather than printed as a zero. The action is part
 * of the card instead of a full-bleed bar under it, which is what made the page look like a form:
 * a channel you have not subscribed to gets the app's filled button, one you have gets the outline.
 */
@Composable
fun ChannelHeader(
    channelInfo: ChannelInfo,
    subscribed: Boolean,
    onToggleSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val subscribers = if (channelInfo.subscribers > 0) {
        stringResource(R.string.subscribers_count, countString(context, channelInfo.subscribers))
    } else {
        null
    }
    val videoCount = if (channelInfo.videos > 0) {
        pluralStringResource(R.plurals.channel_video_count, channelInfo.videos, channelInfo.videos)
    } else {
        null
    }
    val facts = listOfNotNull(subscribers, videoCount).joinToString(" · ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .sharedContainer("youpipe-channel-${channelInfo.channelID}"),
        shape = HeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(Modifier.padding(Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(HeroAvatarSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(channelInfo.avatar)
                            .memoryCacheKey("channel-avatar-${channelInfo.channelID}")
                            .build(),
                        contentDescription = null,
                        Modifier
                            .fillMaxSize()
                            .sharedContent("youpipe-channel-avatar-${channelInfo.channelID}"),
                    )
                }
                Spacer(Modifier.width(Spacing.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        channelInfo.name.decodeHtml(),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (facts.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.xs))
                        Text(
                            facts,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.lg))
            if (subscribed) {
                OutlinedButton(
                    onClick = onToggleSubscription,
                    modifier = Modifier.fillMaxWidth(),
                    shape = HeroButtonShape,
                ) {
                    Text(stringResource(R.string.action_unsubscribe))
                }
            } else {
                Button(
                    onClick = onToggleSubscription,
                    modifier = Modifier.fillMaxWidth(),
                    shape = HeroButtonShape,
                ) {
                    Text(stringResource(R.string.action_subscribe))
                }
            }
        }
    }
}
