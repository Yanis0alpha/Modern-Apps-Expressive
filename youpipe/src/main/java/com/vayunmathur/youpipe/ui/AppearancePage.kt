package com.vayunmathur.youpipe.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.SettingsSection
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel

/** One colour of the palette, drawn at the end of the palette tile. */
private val SwatchSize = 18.dp

/**
 * Where the app's colours come from.
 *
 * Two choices, because there are exactly two: the palette the app carries, and the wallpaper's
 * own colours. The second is a switch rather than a list because it is a yes or no — and on a
 * phone older than Android 12 the platform cannot extract wallpaper colours at all, so the
 * switch is drawn off and greyed out there, with the reason under it, instead of being offered
 * and silently doing nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearancePage(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    val dynamicColor by ypvm.dynamicColor.collectAsState()
    // Material You is Android 12 and up. Below it there is nothing to extract, which is exactly
    // the case the greyed-out switch is for.
    val wallpaperColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val wallpaperColorsOn = wallpaperColorsAvailable && dynamicColor

    AppScaffold(
        title = stringResource(R.string.settings_appearance),
        backStack = backStack,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            SettingsSection(title = stringResource(R.string.label_colors)) {
                SettingsTile(
                    shape = stackedTileShape(0, 2),
                    modifier = settingsTileSlot(0),
                ) {
                    SettingsTileText(
                        stringResource(R.string.label_veyro_palette),
                        stringResource(R.string.label_veyro_palette_description),
                    )
                    PaletteSwatches()
                }
                SettingsTile(
                    shape = stackedTileShape(1, 2),
                    modifier = settingsTileSlot(1),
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
            }
        }
    }
}

/**
 * The palette at a glance: the accent, the second accent, the third, and the deep purple the
 * cards are built from — the four that say what the app looks like without a paragraph about it.
 *
 * Drawn from [VeyroColorScheme] rather than from the theme in force, because the row is about
 * the palette itself: on Android 12+ with wallpaper colours on, the theme is somebody else's
 * palette and this is what turning the switch off gives back.
 */
@Composable
private fun PaletteSwatches() {
    Row(
        // The tile's own end padding is a hairline; the swatches need the screen margin.
        modifier = Modifier.padding(end = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            VeyroColorScheme.primary,
            VeyroColorScheme.secondary,
            VeyroColorScheme.tertiary,
            VeyroColorScheme.primaryContainer,
        ).forEach { color ->
            Box(
                Modifier
                    .size(SwatchSize)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
