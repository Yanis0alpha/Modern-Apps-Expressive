package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.vayunmathur.library.ui.IconSearch
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.platform.SearchActions
import com.vayunmathur.youpipe.platform.SearchResultRow
import com.vayunmathur.youpipe.platform.SearchUiState

/**
 * The search sheet the home screen's button opens: a sheet rising from the bottom over nine
 * tenths of the screen, with the query field at its top and the results below it.
 *
 * The results are drawn as feed cards ([VideoFeedCard]), not as the overlay's rows: the sheet is
 * a place you scan videos, so a result reads exactly like a video in the home feed - capture,
 * then the panel with title, channel and stats. Channels keep [ChannelRow], which is already a
 * full-width row and has no capture to show.
 *
 * Stateless like [SearchScreen]: the query, the results and every tap are the caller's. Opening a
 * result closes the sheet first, so the video page is never revealed behind a sheet that is still
 * sliding away.
 */
@Composable
fun SearchSheet(
    state: SearchUiState,
    actions: SearchActions,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                // Nine tenths of the window, leaving the strip above showing the page the sheet
                // came from.
                .fillMaxHeight(0.9f)
                .imePadding()
                .padding(horizontal = Spacing.lg),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = actions::setSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(UiR.string.search)) },
                leadingIcon = { IconSearch() },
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
}
