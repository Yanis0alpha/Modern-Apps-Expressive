package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.image.ImageRequest
import com.vayunmathur.library.image.compose.AsyncImage
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.IconAdd
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconEdit
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.LinearProgressIndicator
import com.vayunmathur.library.ui.ListItem
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.pressedShape
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.BottomNavBarFloatingMargin
import com.vayunmathur.library.util.BottomNavBarHeight
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.library.util.sharedContainer
import com.vayunmathur.library.util.sharedContent
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.network.decodeHtml
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsPage(
    backStack: NavBackStack<Route>,
    youPipeViewModel: YouPipeViewModel,
) {
    val subscriptions by youPipeViewModel.subscriptions.collectAsState()
    val categories by youPipeViewModel.categoryNames.collectAsState()
    val fetchProgress by youPipeViewModel.fetchProgress.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var groupSheetOpen by remember { mutableStateOf(false) }

    // A plain scrolling list with no top bar: LazyListScaffold with no title draws none,
    // and owns the list insets the raw Scaffold + LazyColumn pair was deriving by hand.
    //
    // Black, like the feed, and the groups tile floats over it rather than sitting in the list:
    // the groups are what this page is for, so naming one is reachable from anywhere in it.
    LazyListScaffold(
        containerColor = Color.Black,
        overlay = {
            GroupsTile(
                onAdd = { groupSheetOpen = true },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = Spacing.sm)
                    .padding(horizontal = BottomNavBarFloatingMargin),
            )
        },
    ) {
            // Room under the floating bar for the first row: the bar is as tall as the
            // navigation one, plus the gap it keeps from the top.
            item { Spacer(Modifier.height(80.dp)) }
            if (fetchProgress in 0f..1f) {
                item {
                    ListItem(
                        content = { Text(stringResource(R.string.loading_recent_subscriptions)) },
                        trailingContent = {
                            LinearProgressIndicator(
                                progress = { fetchProgress },
                                modifier = Modifier.width(64.dp)
                            )
                        }
                    )
                }
            }
            item {
                ListItem(modifier = Modifier.clickable {
                    backStack.add(Route.SubscriptionVideosPage(null))
                }) {
                    Text(stringResource(R.string.label_all_subscriptions))
                }
            }
            items(categories, key = { it }) {
                ListItem(modifier = Modifier.clickable {
                    backStack.add(Route.SubscriptionVideosPage(it))
                }, trailingContent = {
                    IconButton({
                        backStack.add(Route.CreateSubscriptionCategory(it))
                    }) {
                        IconEdit()
                    }
                }) {
                    Text(it)
                }
            }
            item {
                ListItem { Text(stringResource(R.string.label_channels)) }
            }
            items(subscriptions, key = { it.id }) {
                // Only this list is keyed, not the channel rows in the search overlay on the next
                // tab: one key needs one origin, and the pager composes both mid-swipe.
                ListItem(modifier = Modifier
                    .sharedContainer("youpipe-channel-${it.channelID}")
                    .clickable { backStack.add(Route.ChannelPage(it.channelID)) },
                    overlineContent = {}, supportingContent = {}, leadingContent = {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(it.avatarURL)
                            .memoryCacheKey("sub-avatar-${it.id}")
                            .build(),
                        contentDescription = null,
                        Modifier.sharedContent("youpipe-channel-avatar-${it.channelID}")
                            .size(24.dp)
                            .clip(CircleShape)
                    )
                }) {
                    Text(it.name.decodeHtml())
                }
            }
    }

    if (groupSheetOpen) {
        CreateGroupSheet(
            existingNames = categories,
            onCreate = { name ->
                groupSheetOpen = false
                scope.launch { youPipeViewModel.replaceCategory(null, name, emptyList()) }
            },
            onDismiss = { groupSheetOpen = false },
        )
    }
}

/**
 * The floating groups bar: a tile with a button in it.
 *
 * The tile is the band - full width between the floating margins, the navigation bar's height and
 * round ends, in the Material You container colour. It is decoration and takes no touch: the word
 * sits at its far left, and nothing else about it responds.
 *
 * The one control is the button **in** the tile, at its far right: a filled icon button, which is
 * what makes the difference between "the bar is a button" and "there is a button on the bar".
 */
@Composable
private fun GroupsTile(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BottomNavBarHeight)
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = Spacing.lg, end = Spacing.sm),
    ) {
        Text(
            stringResource(R.string.label_groups),
            modifier = Modifier.align(Alignment.CenterStart),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.titleMedium,
        )
        GroupsAddButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/**
 * The "+" in the tile, with the floating action button's contour: round at rest, squaring off
 * under the finger and springing back when it is let go.
 *
 * The morph is [pressedShape] rather than a button component, because the button has to be the
 * size the tile wants - 40 dp, inside a 64 dp band - and a FAB's own minimum is larger than that.
 * What is kept is the part that is recognisably a FAB: the corner radius moving, on the fast
 * spatial spring, driven by the press itself.
 */
@Composable
private fun GroupsAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(pressedShape(pressed = pressed, restingPercent = 50, pressedPercent = 24))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        IconAdd(tint = MaterialTheme.colorScheme.onPrimary)
    }
}
