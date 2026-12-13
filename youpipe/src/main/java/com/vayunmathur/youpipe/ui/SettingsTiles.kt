package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconCheck
import com.vayunmathur.library.ui.IconClose
import com.vayunmathur.library.ui.LocalContentColor
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Slider
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.ui.Switch
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface

/** What Material fades a disabled control to. */
private const val DisabledAlpha = 0.38f

/** How tall a settings tile is before its supporting line. */
private val SettingsTileHeight = 56.dp

/** The icon inside a switch thumb, at the M3 size. */
private val SwitchIconSize = 16.dp

/**
 * A switch's state and what it does, for a tile that toggles.
 *
 * A tile is either an entry or a switch, never both, so this is the whole difference: when it is
 * not null the tile toggles and reports itself as a switch rather than as a button.
 */
internal class SettingsToggle(
    val checked: Boolean,
    /** False where the platform cannot do what the switch asks: the row goes grey and inert. */
    val enabled: Boolean = true,
    val onCheckedChange: (Boolean) -> Unit,
)

/** The side margins of a settings page, plus the feed's 2 dp above every tile but the first. */
internal fun settingsTileSlot(index: Int): Modifier =
    Modifier
        .padding(horizontal = Spacing.md)
        .padding(top = if (index == 0) 0.dp else StackedTileGap)

/**
 * One entry of a settings page, wearing the feed's tile.
 *
 * The settings used to be bare rows on the page background; they are now the same card the feed,
 * the history, the library and the subscriptions use - one tone, the 24/4 corners, the 2 dp gap -
 * so a settings page reads like the rest of the app. The stack is built by the caller (see
 * [stackedTileShape]); this only draws one tile.
 *
 * [onClick] null means a row that only shows a value and must not ripple or claim to be
 * touchable. [toggle] turns it into a switch row, toggled by the whole tile. [content] fills the
 * row: [SettingsTileText], plus whatever the entry has instead of nothing.
 */
@Composable
internal fun SettingsTile(
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    toggle: SettingsToggle? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingsTileHeight)
                .padding(start = Spacing.lg, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
    // A settings stack is a connected group like any other: held, its tile widens and the rest of
    // the page's tiles give way, which is what makes the stack read as one control.
    val surfaceModifier = modifier.fillMaxWidth().then(Modifier.tileGroupGive())
    val tone = MaterialTheme.colorScheme.surfaceContainerHighest
    // A turned-off switch greys its own thumb but not the words beside it; dimming the content
    // colour is what makes the whole row read as unavailable rather than as off.
    val dimmed = toggle != null && !toggle.enabled
    val rowContent: @Composable () -> Unit = {
        if (dimmed) {
            CompositionLocalProvider(
                LocalContentColor provides LocalContentColor.current.copy(alpha = DisabledAlpha),
            ) { row() }
        } else {
            row()
        }
    }
    when {
        toggle != null -> Surface(
            modifier = surfaceModifier.toggleable(
                value = toggle.checked,
                enabled = toggle.enabled,
                role = Role.Switch,
                onValueChange = toggle.onCheckedChange,
            ),
            shape = shape,
            color = tone,
        ) { rowContent() }
        onClick != null -> Surface(
            onClick = onClick,
            modifier = surfaceModifier,
            shape = shape,
            color = tone,
        ) { rowContent() }
        else -> Surface(modifier = surfaceModifier, shape = shape, color = tone) { rowContent() }
    }
}

/**
 * The title, and the line under it, of a [SettingsTile]. Takes the row's remaining width.
 *
 * [enabled] false dims the supporting line to match a [SettingsToggle] the platform cannot honour.
 */
@Composable
internal fun RowScope.SettingsTileText(title: String, supporting: String? = null, enabled: Boolean = true) {
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(vertical = Spacing.md),
    ) {
        Text(
            title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (supporting != null) {
            Text(
                supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (enabled) 1f else DisabledAlpha,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The switch at the end of a switch tile: a tick in the thumb when on, a cross when off.
 *
 * M3's icon'd switch is what says "on" or "off" without reading the label, and having *both*
 * states say it is what makes the pair read as one control - a thumb that is plain when off looks
 * like a switch that has no icon at all.
 *
 * The tile around it does the toggling, so the switch itself takes no touch: it reports the state
 * and nothing else, and the tile's semantics carry the [Role.Switch] for the whole row.
 */
@Composable
internal fun SettingsSwitch(checked: Boolean, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        thumbContent = {
            if (checked) IconCheck(Modifier.size(SwitchIconSize))
            else IconClose(Modifier.size(SwitchIconSize))
        },
    )
}

/**
 * A settings tile that holds a dial: its label, then the slider under it.
 *
 * A slider needs the tile's whole width and a little height to be usable with a thumb, so it is
 * laid out down the tile rather than across it - and it still wears the tile's tone, corners and
 * gaps, so a dial looks like the choice it belongs to instead of floating on the page.
 */
@Composable
internal fun SettingsSliderTile(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.lg, end = Spacing.md, top = Spacing.md, bottom = Spacing.xs),
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Slider(
                value = value.coerceIn(0f, 1f),
                onValueChange = onValueChange,
                valueRange = 0f..1f,
            )
        }
    }
}

/** The glyph that opens a setting: an icon on one of the expressive shapes. */
private val SettingsGlyphSize = 40.dp

/**
 * The glyph that opens a settings tile.
 *
 * The M3 expressive shapes are what give each setting its own silhouette - a cookie, a flower, a
 * ghost - while the icon inside says which setting it is. Round, or nearly: a narrow shape (an
 * arrow, a triangle) turns into a sliver at 40 dp and stops reading as a shape at all.
 *
 * The pick is fixed per setting rather than random per launch, so the same entry always wears the
 * same silhouette: a shape that moves is a shape you cannot learn.
 */
@Composable
internal fun SettingsGlyph(shape: Shape, icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(SettingsGlyphSize)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            icon()
        }
    }
}
