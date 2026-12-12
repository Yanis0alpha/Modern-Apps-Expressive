package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.VerticalDivider
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.VideoDetailActions
import com.vayunmathur.youpipe.platform.VideoDetailUiState
import kotlinx.coroutines.launch

/**
 * The video screen with the player supplied as a slot.
 *
 * Stateless, so the store listing preview can render it — which is also why the player is a
 * slot rather than a call: Layoutlib cannot draw an ExoPlayer surface, so a preview simply
 * leaves it out.
 *
 * On expanded widths (large tablets, ChromeOS, desktop) the tabs become a side-by-side
 * two-pane: player, details and description scroll in the left pane while comments and
 * related fill the right pane.
 */
@Composable
fun VideoDetailScreen(
    state: VideoDetailUiState,
    actions: VideoDetailActions,
    fullscreen: Boolean = false,
    /** Which of comments / related / description opens first. A seam for the previews. */
    initialTab: Int = 0,
    /** Morphs the title out of the feed row the user tapped. Null when nothing morphs into it. */
    titleSharedKey: Any? = null,
    /**
     * The layer the information below the player is drawn on. On a phone it carries the movement
     * that takes the information down and away as the picture folds into the corner - the picture
     * belongs to the corner, the title and the comments do not.
     */
    infoModifier: Modifier = Modifier,
    /**
     * What the screen paints behind itself. The page that folds into a corner passes a transparent
     * one, because the screen it was opened from is still composed underneath and has to show
     * through as the page shrinks - the layers inside carry their own ground.
     */
    containerColor: Color = MaterialTheme.colorScheme.background,
    player: @Composable () -> Unit = {},
) {
    AppScaffold(topBar = {}, containerColor = containerColor) { paddingValues ->
        val modifier = if(fullscreen) Modifier.padding(top = paddingValues.calculateTopPadding(), bottom = paddingValues.calculateBottomPadding()) else Modifier.padding(paddingValues)
        Column(modifier) {
            if (state.loaded) {
                if (!fullscreen && isExpandedWidth()) {
                    // Desktop: player, details and description scroll in the left pane;
                    // comments and related tabs fill the right pane.
                    Row(Modifier.fillMaxSize()) {
                        Column(
                            Modifier.weight(0.62f).fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            player()
                            VideoDetails(state, actions, titleSharedKey)
                            LinkifiedText(
                                text = state.description,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                        VerticalDivider()
                        Column(Modifier.weight(0.38f).fillMaxHeight()) {
                            DetailTabs(state, actions, initialTab.coerceIn(0, 1), withDescription = false)
                        }
                    }
                } else {
                    player()
                    Column(Modifier.fillMaxWidth().weight(1f).then(infoModifier)) {
                        VideoDetails(state, actions, titleSharedKey)

                        if(!fullscreen) {
                            DetailTabs(state, actions, initialTab, withDescription = true, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * The comments/related(/description) pager under — or, on expanded widths, beside — the
 * player. Split out so the compact tabbed column and the expanded side pane share one
 * implementation; on expanded widths the description already scrolls under the player,
 * so [withDescription] drops its tab.
 */
@Composable
internal fun DetailTabs(
    state: VideoDetailUiState,
    actions: VideoDetailActions,
    initialTab: Int,
    withDescription: Boolean,
    modifier: Modifier = Modifier,
) {
    val tabLabels = if (withDescription) {
        listOf(R.string.label_comments, R.string.label_related_videos, R.string.label_description)
    } else {
        listOf(R.string.label_comments, R.string.label_related_videos)
    }
    val pagerState = rememberPagerState(
        initialPage = initialTab.coerceIn(0, tabLabels.size - 1),
        pageCount = { tabLabels.size },
    )
    val coroutineScope = rememberCoroutineScope()

    Column(modifier) {
        DetailTabGroup(
            labels = tabLabels,
            selectedIndex = pagerState.currentPage,
            onSelect = { index -> coroutineScope.launch { pagerState.animateScrollToPage(index) } },
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Top // Ensures content starts at top
        ) { page ->
            when (page) {
                0 -> CommentsSection(state.comments)
                1 -> RelatedVideosSection(state.relatedVideos, actions::openVideo)
                else -> DescriptionSection(state.description)
            }
        }
    }
}

/** The group's height: the size of a control, the same as an action segment. */
private val TabTileHeight = 44.dp

/**
 * The three sections as one connected group of tiles, in the app's own geometry: 24 dp on the
 * ends, 4 dp where two tiles meet, 2 dp between them.
 *
 * The selected tile is the one filled with the container colour; the others sit on the plain
 * tone. It replaces the tab row with something you can press, and the pager underneath still
 * swipes, so both gestures keep working.
 */
@Composable
private fun DetailTabGroup(
    labels: List<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = Spacing.lg)
            .padding(top = Spacing.sm, bottom = Spacing.xs)
            .height(TabTileHeight),
        horizontalArrangement = Arrangement.spacedBy(StackedTileGap),
    ) {
        labels.forEachIndexed { index, labelRes ->
            val selected = selectedIndex == index
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                shape = connectedSegmentShape(index, labels.size),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(labelRes),
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Spacing.sm),
                    )
                }
            }
        }
    }
}
