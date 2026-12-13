package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.IconBackup
import com.vayunmathur.library.ui.IconBrush
import com.vayunmathur.library.ui.IconInfo
import com.vayunmathur.library.ui.IconSettings
import com.vayunmathur.library.ui.IconSkipNext
import com.vayunmathur.library.ui.IconTune
import com.vayunmathur.library.ui.MaterialShapes
import com.vayunmathur.library.ui.toShape
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.R as UiR
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.domain.RecommendationPreset
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.YouPipeViewModel.Companion.ALL_SPONSOR_CATEGORIES

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    val sponsorBlockCategories by ypvm.sponsorBlockCategories.collectAsState()
    val recPrefs by ypvm.recommendationPreferences.collectAsState()

    val blockedCount = sponsorBlockCategories.count { it in ALL_SPONSOR_CATEGORIES }
    val currentPreset = RecommendationPreset.entries.firstOrNull { it.name == recPrefs.preset }
    val presetSummary = currentPreset?.let { presetLabel(it) } ?: stringResource(R.string.preset_custom)

    // Six entries, one connected stack, like every other list in the app.
    val slots = 6

    // On the page's ground with the name in a pill, like the library: the settings have no back
    // arrow to host, and the tiles carry the page better against its own tone than against the
    // window's.
    LazyListScaffold(
        containerColor = MaterialTheme.colorScheme.background,
        overlay = {
            TitlePill(
                stringResource(UiR.string.settings),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = Spacing.sm),
            )
        },
    ) {
        item(key = "title-inset") { Spacer(Modifier.height(TitlePillInset)) }
        item(key = "settings-general") {
            SettingsTile(
                shape = stackedTileShape(0, slots),
                modifier = settingsTileSlot(0),
                onClick = { backStack.add(Route.SettingsGeneral) },
            ) {
                SettingsGlyph(MaterialShapes.Cookie9Sided.toShape()) { IconSettings(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(stringResource(R.string.settings_general_content))
            }
        }
        item(key = "settings-appearance") {
            SettingsTile(
                shape = stackedTileShape(1, slots),
                modifier = settingsTileSlot(1),
                onClick = { backStack.add(Route.SettingsAppearance) },
            ) {
                SettingsGlyph(MaterialShapes.Cookie12Sided.toShape()) { IconBrush(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(stringResource(R.string.settings_appearance))
            }
        }
        item(key = "settings-sponsorblock") {
            SettingsTile(
                shape = stackedTileShape(2, slots),
                modifier = settingsTileSlot(2),
                onClick = { backStack.add(Route.SettingsSponsorBlock) },
            ) {
                SettingsGlyph(MaterialShapes.Pill.toShape()) { IconSkipNext(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(
                    stringResource(R.string.settings_sponsorblock),
                    pluralStringResource(
                        R.plurals.settings_sponsorblock_summary,
                        blockedCount,
                        blockedCount,
                        ALL_SPONSOR_CATEGORIES.size,
                    ),
                )
            }
        }
        item(key = "settings-recommendations") {
            SettingsTile(
                shape = stackedTileShape(3, slots),
                modifier = settingsTileSlot(3),
                onClick = { backStack.add(Route.SettingsRecommendations) },
            ) {
                SettingsGlyph(MaterialShapes.Ghostish.toShape()) { IconTune(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(
                    stringResource(R.string.label_recommendations),
                    presetSummary,
                )
            }
        }
        item(key = "settings-data") {
            SettingsTile(
                shape = stackedTileShape(4, slots),
                modifier = settingsTileSlot(4),
                onClick = { backStack.add(Route.SettingsData) },
            ) {
                SettingsGlyph(MaterialShapes.Arch.toShape()) { IconBackup(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(stringResource(R.string.settings_data))
            }
        }
        item(key = "settings-about") {
            SettingsTile(
                shape = stackedTileShape(5, slots),
                modifier = settingsTileSlot(5),
                onClick = { backStack.add(Route.About) },
            ) {
                SettingsGlyph(MaterialShapes.Flower.toShape()) { IconInfo(Modifier.size(20.dp)) }
                Spacer(Modifier.width(Spacing.md))
                SettingsTileText(stringResource(R.string.about_title))
            }
        }
    }
}
