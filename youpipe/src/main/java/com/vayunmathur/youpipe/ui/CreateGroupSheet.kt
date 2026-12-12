package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.ModalBottomSheet
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.rememberModalBottomSheetState
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.youpipe.R

/**
 * The sheet the subscriptions page's "+" opens: a name, and a button to create the group.
 *
 * Only a name. The form the pencil opens asks for channels as well, because that is what changing
 * a group is; making one is naming it, and its channels can follow later. That is why a group can
 * now be empty - see `SubscriptionGroup`.
 *
 * Nothing half-typed is thrown away: dismissing keeps nothing, but the button stays disabled until
 * the name is both non-blank and unused, so a duplicate cannot be created by accident.
 */
@Composable
fun CreateGroupSheet(
    existingNames: List<String>,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    val trimmed = name.trim()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
        ) {
            Text(
                stringResource(R.string.title_create_group),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(Spacing.md))
            OutlinedTextField(
                name,
                { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_category_name)) },
                singleLine = true,
            )
            Spacer(Modifier.height(Spacing.lg))
            Button(
                { onCreate(trimmed) },
                Modifier.fillMaxWidth(),
                enabled = trimmed.isNotEmpty() && trimmed !in existingNames,
            ) {
                Text(stringResource(UiR.string.create))
            }
        }
    }
}
