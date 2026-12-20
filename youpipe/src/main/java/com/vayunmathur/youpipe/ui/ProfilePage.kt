package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.IconDownload
import com.vayunmathur.library.ui.IconHistory
import com.vayunmathur.library.ui.IconSave
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.library.ui.R as UiR

/** How many entries the hub's stack holds, for the ends of it to be rounded. */
private const val ProfileSlots = 3

/**
 * The viewer's own page: everything the app keeps for them, behind one tab.
 *
 * It exists because the bar has five places and the feeds want three of them. History and Saved
 * were each a tab, which meant two fifths of the bar spent on lists that are opened far less
 * often than Home or Subscriptions - and no room at all for Shorts. Here they are rows of one
 * connected stack, with Downloads beside them: the three lists that are *about* what the viewer
 * has watched, kept and taken with them, in the order they are reached for.
 *
 * Rows rather than a page each: the hub says where everything is without loading anything, so it
 * opens instantly and every count on it is already known.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfilePage(backStack: NavBackStack<Route>, ypvm: YouPipeViewModel) {
    val history by ypvm.historyVideosByRecency.collectAsStateWithLifecycle()
    val playlists by ypvm.playlists.collectAsStateWithLifecycle()
    val downloads by ypvm.downloadedVideos.collectAsStateWithLifecycle()

    // The playlists the viewer made; Watch later is the app's, not theirs, and lives inside Saved
    // anyway, so counting it here would promise a folder the row does not show.
    val savedFolders = playlists.count { !it.mandatory }

    // On the page's own ground with the name in a pill, like the settings: there is no back arrow
    // to host, and a bar would take a band of window the list can never scroll into.
    LazyListScaffold(
        containerColor = MaterialTheme.colorScheme.background,
        overlay = {
            TitlePill(
                stringResource(R.string.title_profile),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = Spacing.sm),
            )
        },
    ) {
        item(key = "title-inset") { Spacer(Modifier.height(TitlePillInset)) }
        item(key = "profile-history") {
            StackedTile(
                title = stringResource(R.string.title_history),
                // An empty list says nothing rather than saying zero: a supporting line is a
                // fact worth reading, and "0 videos" is not.
                supporting = if (history.isEmpty()) {
                    null
                } else {
                    pluralStringResource(R.plurals.playlist_video_count, history.size, history.size)
                },
                shape = stackedTileShape(0, ProfileSlots),
                onClick = { backStack.add(Route.History) },
                leading = { IconHistory() },
                modifier = settingsTileSlot(0),
            )
        }
        item(key = "profile-saved") {
            StackedTile(
                title = stringResource(UiR.string.saved),
                supporting = pluralStringResource(
                    R.plurals.profile_playlist_count,
                    savedFolders,
                    savedFolders,
                ),
                shape = stackedTileShape(1, ProfileSlots),
                onClick = { backStack.add(Route.Saved) },
                leading = { IconSave() },
                modifier = settingsTileSlot(1),
            )
        }
        item(key = "profile-downloads") {
            StackedTile(
                title = stringResource(R.string.title_downloads),
                supporting = if (downloads.isEmpty()) {
                    stringResource(R.string.downloads_empty)
                } else {
                    pluralStringResource(
                        R.plurals.playlist_video_count,
                        downloads.size,
                        downloads.size,
                    )
                },
                shape = stackedTileShape(2, ProfileSlots),
                onClick = { backStack.add(Route.Downloads) },
                leading = { IconDownload() },
                modifier = settingsTileSlot(2),
            )
        }
    }
}
