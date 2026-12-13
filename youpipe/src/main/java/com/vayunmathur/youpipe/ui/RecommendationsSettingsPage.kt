package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.vayunmathur.library.ui.animatedColor
import com.vayunmathur.library.ui.animatedDp
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.Button
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.OutlinedTextField
import com.vayunmathur.library.ui.SettingsSection
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.domain.RecSource
import com.vayunmathur.youpipe.domain.RecommendationPreset
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.resetAlgorithm
import com.vayunmathur.youpipe.platform.setDiscoveryFamiliar
import com.vayunmathur.youpipe.platform.setFocusedDiverse
import com.vayunmathur.youpipe.platform.setFreshEvergreen
import com.vayunmathur.youpipe.platform.setHideLive
import com.vayunmathur.youpipe.platform.setHidePaid
import com.vayunmathur.youpipe.platform.setHideShorts
import com.vayunmathur.youpipe.platform.setMaxDuration
import com.vayunmathur.youpipe.platform.setMinDuration
import com.vayunmathur.youpipe.platform.setPreset
import com.vayunmathur.youpipe.platform.toggleSource

private val SOURCE_TOGGLES = listOf(
    RecSource.RELATED to R.string.label_source_related,
    RecSource.TRENDING to R.string.label_source_trending,
    RecSource.SUBSCRIPTION to R.string.label_source_subscription,
    RecSource.TOP_CHANNEL to R.string.label_source_top_channel,
    RecSource.SEARCH to R.string.label_source_search,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationsSettingsPage(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    val recPrefs by ypvm.recommendationPreferences.collectAsState()

    AppScaffold(
        // No band: the way back and the page's name float over it, each in a pill.
        topBar = {
            TopPillBar(
                start = { BackPill(backStack) },
                centre = { TitlePill(stringResource(R.string.label_recommendations)) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            PresetGroup(
                selectedName = recPrefs.preset,
                onSelect = { ypvm.setPreset(it) },
            )

            val dials = 3
            SettingsSliderTile(
                title = stringResource(R.string.label_dial_discovery),
                value = recPrefs.discoveryFamiliar,
                onValueChange = { ypvm.setDiscoveryFamiliar(it) },
                shape = stackedTileShape(0, dials),
                modifier = settingsTileSlot(0),
            )
            SettingsSliderTile(
                title = stringResource(R.string.label_dial_fresh),
                value = recPrefs.freshEvergreen,
                onValueChange = { ypvm.setFreshEvergreen(it) },
                shape = stackedTileShape(1, dials),
                modifier = settingsTileSlot(1),
            )
            SettingsSliderTile(
                title = stringResource(R.string.label_dial_diverse),
                value = recPrefs.focusedDiverse,
                onValueChange = { ypvm.setFocusedDiverse(it) },
                shape = stackedTileShape(2, dials),
                modifier = settingsTileSlot(2),
            )

            SettingsSection(title = stringResource(R.string.label_rec_sources)) {
                SOURCE_TOGGLES.forEachIndexed { index, (source, labelRes) ->
                    val enabled = when (source) {
                        RecSource.RELATED -> recPrefs.sourceRelated
                        RecSource.TRENDING -> recPrefs.sourceTrending
                        RecSource.SUBSCRIPTION -> recPrefs.sourceSubscription
                        RecSource.TOP_CHANNEL -> recPrefs.sourceTopChannel
                        RecSource.SEARCH -> recPrefs.sourceSearch
                    }
                    SettingsTile(
                        shape = stackedTileShape(index, SOURCE_TOGGLES.size),
                        modifier = settingsTileSlot(index),
                        toggle = SettingsToggle(enabled) { ypvm.toggleSource(source) },
                    ) {
                        SettingsTileText(stringResource(labelRes))
                        SettingsSwitch(enabled)
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.label_rec_content_filters)) {
                SettingsTile(
                    shape = stackedTileShape(0, 3),
                    modifier = settingsTileSlot(0),
                    toggle = SettingsToggle(recPrefs.hideShorts) { ypvm.setHideShorts(it) },
                ) {
                    SettingsTileText(stringResource(R.string.label_hide_shorts))
                    SettingsSwitch(recPrefs.hideShorts)
                }
                SettingsTile(
                    shape = stackedTileShape(1, 3),
                    modifier = settingsTileSlot(1),
                    toggle = SettingsToggle(recPrefs.hideLive) { ypvm.setHideLive(it) },
                ) {
                    SettingsTileText(stringResource(R.string.label_hide_live))
                    SettingsSwitch(recPrefs.hideLive)
                }
                SettingsTile(
                    shape = stackedTileShape(2, 3),
                    modifier = settingsTileSlot(2),
                    toggle = SettingsToggle(recPrefs.hidePaid) { ypvm.setHidePaid(it) },
                ) {
                    SettingsTileText(stringResource(R.string.label_hide_paid))
                    SettingsSwitch(recPrefs.hidePaid)
                }
                DurationField(
                    label = stringResource(R.string.label_min_duration),
                    seconds = recPrefs.minDurationSec,
                    onChange = { ypvm.setMinDuration(it) },
                )
                DurationField(
                    label = stringResource(R.string.label_max_duration),
                    seconds = recPrefs.maxDurationSec,
                    onChange = { ypvm.setMaxDuration(it) },
                )
            }

            SettingsTile(
                shape = stackedTileShape(0, 1),
                modifier = settingsTileSlot(0),
                onClick = { backStack.add(Route.ManageInterests) },
            ) {
                SettingsTileText(stringResource(R.string.title_manage_interests))
            }
            Button(
                onClick = { ypvm.resetAlgorithm() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.action_reset_algorithm))
            }
        }
    }
}

/** The corners the group is built from: the outer ends, the facing edges, and a rounded selection. */
private val SegmentEdgeCorner = 24.dp
private val SegmentInnerCorner = 4.dp

/** Large enough that Compose clamps it to half the segment: a stadium however tall the label makes it. */
private val SegmentRoundCorner = 96.dp

/**
 * The presets as one connected, single-choice group: the M3 connected button group, in the app's
 * geometry - 24 dp on the ends, 4 dp on the facing edges, the feed's 2 dp between.
 *
 * They sit in a row, never one under another: a preset is a choice between neighbours, and a
 * choice you have to scroll to compare is not a choice. Labels wrap inside their own segment (the
 * longest one needs three lines) and every segment is the same width and the same height, so the
 * group reads as one control rather than as four buttons that happen to be near each other.
 */
@Composable
private fun PresetGroup(selectedName: String, onSelect: (RecommendationPreset) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(StackedTileGap),
    ) {
        RecommendationPreset.entries.forEachIndexed { index, preset ->
            val selected = preset.name == selectedName
            // Expressive selection: the chosen segment rounds off to a stadium while its
            // neighbours keep the connected geometry - the corner on each side animates to a
            // radius large enough to clamp to half the segment, which is what "round" is.
            val last = index == RecommendationPreset.entries.lastIndex
            val startCorner = animatedDp(
                if (selected) SegmentRoundCorner
                else if (index == 0) SegmentEdgeCorner
                else SegmentInnerCorner
            )
            val endCorner = animatedDp(
                if (selected) SegmentRoundCorner
                else if (last) SegmentEdgeCorner
                else SegmentInnerCorner
            )
            Surface(
                onClick = { onSelect(preset) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(
                    topStart = startCorner,
                    bottomStart = startCorner,
                    topEnd = endCorner,
                    bottomEnd = endCorner,
                ),
                color = animatedColor(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                contentColor = animatedColor(
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.xs, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        presetLabel(preset),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun presetLabel(preset: RecommendationPreset): String = when (preset) {
    RecommendationPreset.DISCOVER_MORE -> stringResource(R.string.preset_discover_more)
    RecommendationPreset.BALANCED -> stringResource(R.string.preset_balanced)
    RecommendationPreset.MOSTLY_SUBSCRIPTIONS -> stringResource(R.string.preset_mostly_subscriptions)
    RecommendationPreset.DEEP_DIVES -> stringResource(R.string.preset_deep_dives)
}

@Composable
private fun DurationField(label: String, seconds: Long, onChange: (Long) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = if (seconds > 0) seconds.toString() else "",
            onValueChange = { text -> onChange(text.filter { it.isDigit() }.toLongOrNull() ?: 0L) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(120.dp),
        )
    }
}
