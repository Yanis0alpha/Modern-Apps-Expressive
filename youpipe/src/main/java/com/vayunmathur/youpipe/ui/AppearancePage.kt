package com.vayunmathur.youpipe.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.RefreshMode
import com.vayunmathur.library.ui.SegmentedButton
import com.vayunmathur.library.ui.SegmentedButtonDefaults
import com.vayunmathur.library.ui.SettingsSection
import com.vayunmathur.library.ui.SingleChoiceSegmentedButtonRow
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

/** One colour of a palette, drawn in its row. */
private val DotSize = 14.dp

/** How many tiles the colour stack holds: the wallpaper switch, then one per palette. */
private val ColourSlots = VeyroPalette.entries.size + 1

/**
 * Where the app's colours come from.
 *
 * Three answers, in the order they take effect: the brightness (dark, light, or the phone's own),
 * whether to take colours from the wallpaper, and — when not — which palette to wear. The palette
 * rows come last because they are what is left when the switch is off, and choosing one turns the
 * switch off, since a palette that is stored but not used would be a preference that lies.
 *
 * Below Android 12 the platform cannot extract wallpaper colours at all, so the switch is drawn
 * off and greyed out there, with the reason under it, instead of being offered and silently doing
 * nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearancePage(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    val dynamicColor by ypvm.dynamicColor.collectAsState()
    val palette by ypvm.palette.collectAsState()
    val themeMode by ypvm.themeMode.collectAsState()
    val refreshMode by ypvm.refreshMode.collectAsState()

    // Material You is Android 12 and up. Below it there is nothing to extract, which is exactly
    // the case the greyed-out switch is for.
    val wallpaperColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val wallpaperColorsOn = wallpaperColorsAvailable && dynamicColor

    AppScaffold(
        // No band: the way back and the page's name float over it, each in a pill.
        topBar = {
            TopPillBar(
                start = { BackPill(backStack) },
                centre = { TitlePill(stringResource(R.string.settings_appearance)) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSection(title = stringResource(R.string.label_theme)) {
                ThemeModeTile(
                    selected = themeMode,
                    onSelect = { ypvm.setThemeMode(it) },
                    shape = stackedTileShape(0, 1),
                    modifier = settingsTileSlot(0),
                )
            }
            SettingsSection(title = stringResource(R.string.label_colors)) {
                SettingsTile(
                    shape = stackedTileShape(0, ColourSlots),
                    modifier = settingsTileSlot(0),
                    toggle = SettingsToggle(
                        checked = wallpaperColorsOn,
                        enabled = wallpaperColorsAvailable,
                    ) { ypvm.setDynamicColor(it) },
                ) {
                    SettingsTileText(
                        stringResource(R.string.label_dynamic_color),
                        stringResource(
                            if (wallpaperColorsAvailable) R.string.label_dynamic_color_description
                            else R.string.label_dynamic_color_unavailable
                        ),
                        enabled = wallpaperColorsAvailable,
                    )
                    SettingsSwitch(wallpaperColorsOn, enabled = wallpaperColorsAvailable)
                }
                VeyroPalette.entries.forEachIndexed { index, option ->
                    SettingsTile(
                        shape = stackedTileShape(index + 1, ColourSlots),
                        modifier = settingsTileSlot(index + 1),
                        onClick = {
                            ypvm.setPalette(option)
                            // A palette is only worn with the wallpaper's colours off; picking one
                            // is asking to see it, so the switch follows instead of lying.
                            if (wallpaperColorsOn) ypvm.setDynamicColor(false)
                        },
                    ) {
                        PaletteDots(option)
                        Spacer(Modifier.width(Spacing.md))
                        SettingsTileText(stringResource(option.labelRes))
                        SelectionIndicator(isSelected = option == palette)
                    }
                }
                if (wallpaperColorsOn) {
                    Text(
                        stringResource(R.string.label_palette_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = Spacing.lg,
                            end = Spacing.lg,
                            top = Spacing.sm,
                        ),
                    )
                }
            }
            SettingsSection(title = stringResource(R.string.label_refresh)) {
                RefreshModeTile(
                    selected = refreshMode,
                    onSelect = { ypvm.setRefreshMode(it) },
                    shape = stackedTileShape(0, 1),
                    modifier = settingsTileSlot(0),
                )
                // What the chosen mode actually does, in one line: the two names alone say
                // nothing about which way a page moves.
                Text(
                    stringResource(refreshMode.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = Spacing.sm,
                    ),
                )
            }
        }
    }
}

/**
 * The theme tile: the three ways to read the app, as one segmented control.
 *
 * The section heading already says "Theme", so the tile says nothing and shows the choice. The
 * segments take the tile's whole width: three of them beside a label do not fit the 360 dp a phone
 * in portrait gives, and a control that wraps is unreadable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeModeTile(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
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
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.md),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ThemeMode.entries.size,
                        ),
                    ) {
                        Text(stringResource(mode.labelRes))
                    }
                }
            }
        }
    }
}

/** The name each mode wears as a segment. */
private val RefreshMode.labelRes: Int
    get() = when (this) {
        RefreshMode.Follow -> R.string.refresh_mode_follow
        RefreshMode.Elastic -> R.string.refresh_mode_elastic
    }

/** The one line under the control that says what the chosen mode does. */
private val RefreshMode.descriptionRes: Int
    get() = when (this) {
        RefreshMode.Follow -> R.string.refresh_mode_follow_description
        RefreshMode.Elastic -> R.string.refresh_mode_elastic_description
    }

/**
 * The refresh tile: the two ways a page can answer a pull, as one segmented control.
 *
 * Same shape as the theme tile and for the same reason - the section already says "refresh", so
 * the tile is the choice itself, full width, because two labels beside a heading do not fit a
 * phone in portrait.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshModeTile(
    selected: RefreshMode,
    onSelect: (RefreshMode) -> Unit,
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
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.md),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                RefreshMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = RefreshMode.entries.size,
                        ),
                    ) {
                        Text(stringResource(mode.labelRes))
                    }
                }
            }
        }
    }
}

/**
 * The palette at a glance: its two accents and the two tones its cards are built from, drawn in
 * the brightness the app is in, so a palette is judged as it will look rather than as a hex value.
 */
@Composable
private fun PaletteDots(palette: VeyroPalette) {
    val dark = LocalDarkTheme.current
    val swatches = remember(palette, dark) { paletteSwatches(palette, dark) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        swatches.forEach { swatch: Color ->
            Box(
                Modifier
                    .size(DotSize)
                    .clip(CircleShape)
                    .background(swatch)
            )
        }
    }
}
