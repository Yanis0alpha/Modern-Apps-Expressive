package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

/** Dialog to create a new playlist. Disabled while blank or a duplicate name. */
@Composable
fun CreatePlaylist(backStack: NavBackStack<Route>, youPipeViewModel: YouPipeViewModel) {
    val playlists by youPipeViewModel.playlists.collectAsStateWithLifecycle()
    CreatePlaylistDialogContent(
        existingNames = playlists.map { it.name },
        onCreate = { name ->
            youPipeViewModel.playlistOps.createPlaylist(name)
            backStack.pop()
        },
        onDismiss = { backStack.pop() },
    )
}

/**
 * The stateless create-playlist form, rendered directly by screenshot captures and tests.
 *
 * A sheet from the bottom rather than the small centred dialog it grew up as: naming a playlist
 * is one field and one button, and that is the shape this app gives every other one-line question
 * - the folder sheets, the group sheet. The panel itself comes from [SheetFrame], so this form and
 * every other sheet in the app share one edge, one corner radius and one handle.
 *
 * Nothing is half-created: the button stays disabled while the name is blank or already taken,
 * and the field says which of the two it is, instead of leaving a grey button to explain itself.
 */
@Composable
internal fun CreatePlaylistDialogContent(
    existingNames: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val trimmed = name.trim()
    val duplicate = trimmed.isNotEmpty() && trimmed in existingNames
    val canCreate = trimmed.isNotEmpty() && !duplicate
    val focusRequester = remember { FocusRequester() }

    // The sheet opens on the field: it is the only thing there is to fill in, so asking for the
    // keyboard here saves the tap that would otherwise be the whole interaction.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        focusRequester.requestFocus()
    }

    SheetFrame(onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlaylistGlyph()
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.title_create_playlist),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    stringResource(R.string.playlist_name_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Spacing.xl))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            label = { Text(stringResource(R.string.label_playlist_name)) },
            textStyle = MaterialTheme.typography.titleMedium,
            singleLine = true,
            isError = duplicate,
            shape = RoundedCornerShape(Spacing.lg),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canCreate) onCreate(trimmed) }),
            supportingText = if (duplicate) {
                { Text(stringResource(R.string.playlist_name_taken)) }
            } else {
                null
            },
        )
        Spacer(Modifier.height(Spacing.lg))
        Button(
            onClick = { onCreate(trimmed) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = canCreate,
            shape = RoundedCornerShape(Spacing.xl),
        ) {
            Text(
                stringResource(UiR.string.create),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
