package com.vayunmathur.youpipe.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.IconList
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.toShape

/** How big the tile beside a sheet's title is, and the icon inside it. */
private val GlyphSize: Dp = 48.dp
private val GlyphIconSize: Dp = 24.dp

/**
 * The shape a playlist wears, holding the list mark: the tile a sheet about playlists puts beside
 * its title.
 *
 * A nine-sided cookie rather than a rounded square, because the app already uses this silhouette
 * for the things that are containers of other things, and because a sheet opened by tapping a
 * playlist entry should look like it came from that entry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistGlyph() {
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
