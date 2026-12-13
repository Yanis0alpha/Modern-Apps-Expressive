package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.Card
import com.vayunmathur.library.ui.Checkbox
import com.vayunmathur.library.ui.IconAdd
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconList
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.data.Playlist
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.ui.StackedTile
import com.vayunmathur.youpipe.ui.StackedTileGap
import com.vayunmathur.youpipe.ui.VideoInfo
import com.vayunmathur.youpipe.ui.stackedTileShape
import androidx.compose.ui.window.Dialog

/** How tall the picker's playlist list may grow before it scrolls inside the sheet. */
private val PickerMaxHeight = 320.dp

/**
 * Add-to-playlist sheet opened from the video page. Lists Watch later + the user's playlists
 * (Downloads is not a playlist and is excluded), each with a membership checkbox. A "New
 * playlist" field creates a playlist and adds the current video in one step. Membership is
 * staged and applied on OK.
 */
@Composable
fun AddToPlaylist(
    backStack: NavBackStack<Route>,
    youPipeViewModel: YouPipeViewModel,
    videoID: Long,
    includeWatchLater: Boolean = true,
) {
    val allPlaylists by youPipeViewModel.playlists.collectAsStateWithLifecycle()
    val playlists = if (includeWatchLater) allPlaylists else allPlaylists.filter { !it.mandatory }
    val allItems by youPipeViewModel.allPlaylistItems.collectAsStateWithLifecycle()
    val videoState by youPipeViewModel.videoState.collectAsStateWithLifecycle()

    // We just navigated from this video, so its loaded state is the source for the stored row.
    val data = videoState.data
    if (data == null) {
        Dialog({ backStack.pop() }) {
            Card { Text(stringResource(R.string.add_to_playlist), Modifier.padding(16.dp)) }
        }
        return
    }

    val video = VideoInfo(
        data.title, videoID, data.duration, data.views, data.uploadDate, data.thumbnailURL, data.author,
    )

    // playlistIds this video already belongs to, for the checkbox states.
    val membership = remember(allItems, videoID) {
        allItems.filter { it.videoItem.videoID == videoID }.map { it.playlistId }.toSet()
    }

    AddToPlaylistDialogContent(
        playlists = playlists,
        existingNames = allPlaylists.map { it.name },
        membership = membership,
        onCreate = { name -> youPipeViewModel.playlistOps.createPlaylistAndAddVideo(name, video) },
        onConfirm = { selected ->
            val selectedIds = selected.map { it.id }.toSet()
            playlists.forEach { playlist ->
                val wasMember = playlist.id in membership
                val nowMember = playlist.id in selectedIds
                if (nowMember && !wasMember) {
                    youPipeViewModel.playlistOps.addVideoToPlaylist(playlist.id, video)
                } else if (!nowMember && wasMember) {
                    allItems.firstOrNull {
                        it.playlistId == playlist.id && it.videoItem.videoID == videoID
                    }?.let { youPipeViewModel.playlistOps.removeFromPlaylist(it) }
                }
            }
            backStack.pop()
        },
        onDismiss = { backStack.pop() },
    )
}

/**
 * The stateless add-to-playlist picker, rendered directly by screenshot captures and tests.
 *
 * A sheet, like every other question the app asks, rather than the centred alert box it was: the
 * playlists are rendered as one connected stack of tiles - the shape a stack of playlists wears on
 * the saved page - so the picker looks like the thing it is picking. Tapping a tile checks it; the
 * title line counts what is checked so the sheet says what the OK will do before it is pressed.
 *
 * The name field stays open at the bottom: creating a playlist is the other half of this question,
 * and making it a second sheet would be two panels to answer one.
 */
@Composable
internal fun AddToPlaylistDialogContent(
    playlists: List<Playlist>,
    existingNames: List<String>,
    membership: Set<Long>,
    onCreate: (String) -> Unit,
    onConfirm: (Set<Playlist>) -> Unit,
    onDismiss: () -> Unit,
) {
    val watchLaterLabel = stringResource(R.string.playlist_watch_later)

    // Staged by id, not rebuilt from [playlists]: a playlist created from the field mid-sheet
    // arrives with its initial state, while the boxes the user already ticked keep their ticks.
    val staged = remember { mutableStateMapOf<Long, Boolean>() }
    fun isChecked(playlist: Playlist) = staged[playlist.id] ?: (playlist.id in membership)
    val selected = playlists.filter { isChecked(it) }

    var newName by remember { mutableStateOf("") }
    val trimmed = newName.trim()
    val canCreate = trimmed.isNotEmpty() && trimmed !in existingNames
    val create = {
        if (canCreate) {
            onCreate(trimmed)
            newName = ""
        }
    }

    SheetFrame(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlaylistGlyph()
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.add_to_playlist),
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (selected.isNotEmpty()) {
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        stringResource(R.string.selected_count, selected.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        LazyColumn(Modifier.heightIn(max = PickerMaxHeight)) {
            itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { index, playlist ->
                val checked = isChecked(playlist)
                StackedTile(
                    title = if (playlist.mandatory) watchLaterLabel else playlist.name,
                    shape = stackedTileShape(index, playlists.size),
                    onClick = { staged[playlist.id] = !checked },
                    modifier = Modifier.padding(top = if (index == 0) 0.dp else StackedTileGap),
                    leading = { IconList() },
                    // Inert on its own: the tile is the target, and a checkbox that swallowed
                    // the tap would make half the row dead.
                    trailing = { Checkbox(checked = checked, onCheckedChange = null) },
                )
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.new_playlist)) },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                shape = RoundedCornerShape(Spacing.lg),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { create() }),
            )
            IconButton(onClick = { create() }, enabled = canCreate) { IconAdd() }
        }
        Spacer(Modifier.height(Spacing.lg))
        Button(
            onClick = { onConfirm(selected.toSet()) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(Spacing.xl),
        ) {
            Text(
                stringResource(android.R.string.ok),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
