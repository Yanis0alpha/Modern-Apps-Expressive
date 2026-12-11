package com.vayunmathur.youpipe.ui

// SCAFFOLD SEARCH EXCEPTION: expandable Material3 SearchBar whose expanded overlay is the search-results/suggestions surface (see the raw-scaffold exception below)
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.SearchBar
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.EmptyState
import com.vayunmathur.library.ui.ExperimentalMaterial3ExpressiveApi
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.SearchBarDefaults
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.isExpandedWidth
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.homeRecommendationVideoTitleSharedKey
import com.vayunmathur.youpipe.platform.SearchActions
import com.vayunmathur.youpipe.platform.SearchResultRow
import com.vayunmathur.youpipe.platform.SearchUiState
import com.vayunmathur.youpipe.platform.VideoRowState
import kotlinx.coroutines.launch
import kotlin.random.Random


/**
 * Stateless home screen.
 *
 * Everything the user taps inside the screen goes through [actions]. A preview can hand it a
 * freshly-remembered stack.
 */
@Composable
fun SearchScreen(
    state: SearchUiState,
    actions: SearchActions,
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState(initialText = state.query)
    val scope = rememberCoroutineScope()

    fun collapseSearch() {
        scope.launch { searchBarState.animateToCollapsed() }
    }

    // Text field -> ViewModel: forward edits. Keyed on the query too so the
    // comparison never goes stale; the guard drops the initial emission.
    LaunchedEffect(textFieldState, state.query) {
        snapshotFlow { textFieldState.text.toString() }.collect { text ->
            if (text != state.query) actions.setSearchQuery(text)
        }
    }
    // ViewModel -> text field: reflect external query changes.
    LaunchedEffect(state.query) {
        if (textFieldState.text.toString() != state.query) {
            textFieldState.setTextAndPlaceCursorAtEnd(state.query)
        }
    }

    val inputField: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = { query ->
                // The field already holds `query`; make sure the ViewModel sees the
                // exact submitted text before submit reads it.
                actions.setSearchQuery(query)
                // Only collapse when the submit actually navigated somewhere — a
                // plain search has to leave the overlay up to show its results.
                if (actions.submitSearch()) collapseSearch()
            },
            placeholder = { Text(stringResource(UiR.string.search)) },
        )
    }

    AppScaffold(
        topBar = {
            SearchBar(
                state = searchBarState,
                inputField = inputField,
                modifier = Modifier.statusBarsPadding().fillMaxWidth(),
            )
            ExpandedFullScreenSearchBar(
                state = searchBarState,
                inputField = inputField,
            ) {
                LazyColumn {
                    if (state.results.isNotEmpty()) {
                        items(state.results, key = {
                            when (it) {
                                is SearchResultRow.Video -> "v-${it.video.videoID}"
                                is SearchResultRow.Channel -> "c-${it.channelID}"
                            }
                        }) { item ->
                            when (item) {
                                is SearchResultRow.Video -> VideoRow(
                                    row = item.video,
                                    modifier = Modifier.clickable {
                                        collapseSearch()
                                        actions.openVideo(item.video.videoID)
                                    },
                                )
                                is SearchResultRow.Channel -> ChannelRow(item) {
                                    actions.openChannel(item.channelID)
                                }
                            }
                        }
                    } else {
                        items(state.suggestions, key = { it }) { suggestion ->
                            Text(
                                text = suggestion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        textFieldState.setTextAndPlaceCursorAtEnd(suggestion)
                                        actions.setSearchQuery(suggestion)
                                        if (actions.submitSearch()) collapseSearch()
                                    }
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
    ) { paddingValues ->
        FeedBackdrop(Modifier.fillMaxSize().padding(paddingValues)) {
            if (state.recommendationsLoading) {
                // No refresh in flight on this screen: progress text affordance.
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading\u2026")
                }
            } else if (state.recommendations.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_recommendations),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val expandedWidth = isExpandedWidth()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = if (expandedWidth) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    itemsIndexed(state.recommendations, key = { _, row -> row.videoID }) { index, row ->
                        val titleSharedKey = homeRecommendationVideoTitleSharedKey(row.videoID)
                        FeedVideoRow(
                            row = row,
                            openVideo = { videoID -> actions.openVideo(videoID, titleSharedKey) },
                            modifier = if (expandedWidth) {
                                Modifier.widthIn(max = 760.dp).fillMaxWidth()
                            } else {
                                Modifier.fillMaxWidth()
                            },
                            videoTile = true,
                            tileIndex = index,
                            tileCount = state.recommendations.size,
                            // Namespace the source to this Home row and pass the same key to its
                            // destination; other simultaneously composed feeds cannot steal the title.
                            titleSharedKey = titleSharedKey,
                            overflowActions = recommendationOverflowActions(row, actions),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun recommendationOverflowActions(
    row: VideoRowState,
    actions: SearchActions,
): List<Pair<String, () -> Unit>> = listOf(
    stringResource(R.string.action_not_interested) to { actions.notInterested(row.channelKey) },
    stringResource(R.string.action_more_like_this) to { actions.moreLikeThis(row.channelKey) },
    stringResource(R.string.action_pin_channel) to { actions.pinChannel(row.channelKey) },
    stringResource(R.string.action_block_channel) to { actions.blockChannel(row.channelKey) },
)

private data class FeedBackdropShape(
    val x: Float,
    val y: Float,
    val size: Dp,
    val rotation: Float,
    val shapeIndex: Int,
    val colorIndex: Int,
)

/** Six stable, visible Material 3 Expressive shapes behind the recommendation feed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeedBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier.background(MaterialTheme.colorScheme.background)) {
        val shapes = remember {
            val random = Random(0x4D335F)
            List(6) {
                FeedBackdropShape(
                    x = random.nextFloat(),
                    y = random.nextFloat(),
                    size = (128 + random.nextInt(112)).dp,
                    rotation = random.nextInt(-36, 37).toFloat(),
                    shapeIndex = random.nextInt(6),
                    colorIndex = random.nextInt(6),
                )
            }
        }
        val shapeTokens: List<Shape> = listOf(
            MaterialShapes.Arch.toShape(),
            MaterialShapes.Cookie12Sided.toShape(),
            MaterialShapes.Pill.toShape(),
            MaterialShapes.ClamShell.toShape(),
            MaterialShapes.Clover4Leaf.toShape(),
            MaterialShapes.SoftBurst.toShape(),
        )
        val colorTokens = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.errorContainer,
        )

        shapes.forEach { shape ->
            val xRange = (maxWidth - shape.size).coerceAtLeast(0.dp)
            val yRange = (maxHeight - shape.size).coerceAtLeast(0.dp)
            Box(
                Modifier.offset(x = xRange * shape.x, y = yRange * shape.y)
                    .size(shape.size)
                    .rotate(shape.rotation)
                    .clip(shapeTokens[shape.shapeIndex])
                    .background(colorTokens[shape.colorIndex].copy(alpha = 0.38f)),
            )
        }
        content()
    }
}
