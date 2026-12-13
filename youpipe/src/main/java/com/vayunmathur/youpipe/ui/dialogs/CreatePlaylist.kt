package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.IconList
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

/** The radius of a sheet's top edge, at the size the app uses for its larger surfaces. */
private val SheetCorner: Dp = 28.dp

/** The pill of a drag handle: wide enough to read as one, thin enough to look like a grab. */
private val GrabberWidth: Dp = 32.dp
private val GrabberHeight: Dp = 4.dp

/** How big the tile beside the title is, and the icon inside it. */
private val GlyphSize: Dp = 48.dp
private val GlyphIconSize: Dp = 24.dp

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
 * - the folder sheets, the group sheet. The sheet carries the app's shape language with it: a
 * grab handle, a tile whose silhouette names the thing being created, a field with the app's own
 * corners, and one button across the whole width, disabled until the name is one it can use.
 *
 * Nothing is half-created: the button stays disabled while the name is blank or already taken,
 * and the field says which of the two it is, instead of leaving a grey button to explain itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                // Lifted as a whole when the keyboard opens, so the sheet ends above it rather
                // than growing an empty band behind the button.
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    // The backdrop dims and dismisses; the sheet itself must not pass its taps
                    // through to it, or a tap on the panel would close the panel.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .padding(bottom = Spacing.xl),
                ) {
                    Grabber()
                    Spacer(Modifier.height(Spacing.lg))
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
        }
    }
}

/** The handle that says the panel comes from the bottom edge and can go back to it. */
@Composable
private fun Grabber() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = GrabberWidth, height = GrabberHeight)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        )
    }
}

/** The tile beside the title: the shape a playlist wears, holding the list. */
@Composable
private fun PlaylistGlyph() {
    Box(
        Modifier
            .size(GlyphSize)
            .clip(MaterialShapes.Cookie9Sided.toShape())
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        IconList(Modifier.size(GlyphIconSize), tint = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
