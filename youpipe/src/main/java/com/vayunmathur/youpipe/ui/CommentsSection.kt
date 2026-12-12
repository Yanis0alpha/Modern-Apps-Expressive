package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import com.vayunmathur.library.ui.Spacing

/**
 * The comments as a stack of tiles: 24 dp on the ends of the list, 4 dp where two comments meet,
 * 2 dp between them - the same geometry as the groups, the channels and the saved folders.
 */
@Composable
fun CommentsSection(comments: List<Comment>) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(StackedTileGap),
    ) {
        itemsIndexed(
            comments,
            key = { _, c -> "${c.author}|${c.text.hashCode()}" },
        ) { index, comment ->
            CommentTile(comment, stackedTileShape(index, comments.size))
        }
    }
}
