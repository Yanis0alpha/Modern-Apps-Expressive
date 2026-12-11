package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.ExperimentalMaterial3ExpressiveApi
import com.vayunmathur.library.ui.IconRepeat
import com.vayunmathur.library.ui.IconSearch
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.TextField
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.platform.SearchActions
import com.vayunmathur.youpipe.platform.SearchResultRow
import com.vayunmathur.youpipe.platform.SearchUiState

/**
 * The search sheet the home screen's button opens: a sheet rising from the bottom over nine
 * tenths of the screen, holding the query field at its top and the results below it.
 *
 * This is the app's only search surface. The home screen used to carry an expandable search bar
 * of its own as well, and while both existed the two fields fought for focus: typing in the
 * sheet handed the keyboard back to the page mid-sentence.
 */
@Composable
fun SearchSheet(
    state: SearchUiState,
    actions: SearchActions,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        SearchSheetContent(
            state = state,
            actions = actions,
            onDismiss = onDismiss,
            // Nine tenths of the window, leaving the strip above showing the page it came from.
            modifier = Modifier.fillMaxHeight(0.9f),
        )
    }
}

/**
 * The sheet's contents, split from the sheet so it can be composed on its own - a dialog-backed
 * sheet is a second window, which is a poor thing to drive from a test.
 *
 * The results are drawn as feed cards ([VideoFeedCard]), not as rows: the sheet is a place you
 * scan videos, so a result reads exactly like a video in the home feed - capture, then the panel
 * with title, channel and stats. Channels keep [ChannelRow], which is already a full-width row
 * and has no capture to show.
 */
@Composable
internal fun SearchSheetContent(
    state: SearchUiState,
    actions: SearchActions,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .imePadding()
            .padding(horizontal = Spacing.lg),
    ) {
        // A pill, not an outlined box: filled in the card tone with no underline, so the
        // field reads as the top of the sheet rather than as a form input sitting in it.
        TextField(
            value = state.query,
            onValueChange = actions::setSearchQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(UiR.string.search)) },
            leadingIcon = { IconSearch() },
            shape = RoundedCornerShape(percent = 50),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { actions.submitSearch() }),
        )
        // Nothing typed yet: the sheet shows its own mark rather than an empty pane. Once there
        // is a query the list speaks for itself, including when a search came back with nothing.
        if (state.query.isBlank()) {
            SearchStartHint()
        } else {
            SearchResults(state = state, actions = actions, onDismiss = onDismiss)
        }
    }
}

/** The result rows, in the order the extractor returned them: videos and channels interleaved. */
@Composable
private fun SearchResults(
    state: SearchUiState,
    actions: SearchActions,
    onDismiss: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        items(state.results, key = { item ->
            when (item) {
                is SearchResultRow.Video -> "v-${item.video.videoID}"
                is SearchResultRow.Channel -> "c-${item.channelID}"
            }
        }) { item ->
            when (item) {
                is SearchResultRow.Video -> VideoFeedCard(
                    row = item.video,
                    openVideo = { videoID ->
                        onDismiss()
                        actions.openVideo(videoID)
                    },
                )

                is SearchResultRow.Channel -> ChannelRow(item) {
                    onDismiss()
                    actions.openChannel(item.channelID)
                }
            }
        }
    }
}

/**
 * The sheet before its first query: one of the Material shapes holding the same loop the button
 * on the home screen is drawn with, and the invitation under it.
 *
 * A shape rather than a circle or a rounded rectangle, because this is the one place in the sheet
 * that can carry the expressive language - the field above is a pill and the results are feed
 * cards. It sits in the middle of the room the results will take.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchStartHint() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(128.dp)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            IconRepeat(
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.search_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}
