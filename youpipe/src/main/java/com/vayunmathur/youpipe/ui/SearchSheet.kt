package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.vayunmathur.library.ui.IconSearch
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.TextField
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.library.ui.R as UiR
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
}
