package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.ExternalIntents
import com.vayunmathur.library.ui.LazyListScaffold
import com.vayunmathur.library.ui.MaterialTheme
import com.vayunmathur.library.ui.Spacing
import com.vayunmathur.library.ui.Surface
import com.vayunmathur.library.ui.Text
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.youpipe.BuildConfig
import com.vayunmathur.youpipe.R
import com.vayunmathur.youpipe.Route

/** Where the fork lives, and the license the repo carries. */
private const val SOURCE_URL = "https://github.com/Yanis0alpha/Modern-Apps-Expressive"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

/** The mark's size, the ink it sits on, and how many entries stand under it. */
private val MarkSize = 128.dp
private val BrandInk = Color(0xFF2A1658)
private const val AboutSlots = 4

/**
 * Who this build is.
 *
 * A fork needs a face of its own or it is the app it forked with a different name in the
 * launcher, so the page opens on Veyro's logo - the petal blob, the V, and the play triangle it
 * holds - in the first of the page's tiles rather than floating above them. It is the same
 * vector the launcher icon is built from, so the icon and the page can never drift apart.
 *
 * Under it, the three facts a fork owes its users: which build this is, where the source lives,
 * and what it is licensed under. The footer says whose fork it is.
 *
 * No top bar: the page has nothing to put in one, so its name floats in the same pill the
 * settings and the library wear, and back is the system's.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPage(backStack: NavBackStack<Route>) {
    val context = LocalContext.current

    LazyListScaffold(
        containerColor = MaterialTheme.colorScheme.background,
        overlay = {
            TitlePill(
                stringResource(R.string.about_title),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = Spacing.sm),
            )
        },
    ) {
        item(key = "title-inset") { Spacer(Modifier.height(TitlePillInset)) }
        item(key = "about-mark") {
            VeyroTile(
                shape = stackedTileShape(0, AboutSlots),
                modifier = settingsTileSlot(0),
            )
        }
        item(key = "about-version") {
            SettingsTile(
                shape = stackedTileShape(1, AboutSlots),
                modifier = settingsTileSlot(1),
            ) {
                SettingsTileText(
                    stringResource(R.string.about_version),
                    BuildConfig.VERSION_NAME,
                )
            }
        }
        item(key = "about-source") {
            SettingsTile(
                shape = stackedTileShape(2, AboutSlots),
                modifier = settingsTileSlot(2),
                onClick = { ExternalIntents.openUrl(context, SOURCE_URL) },
            ) {
                SettingsTileText(
                    stringResource(R.string.about_source),
                    "github.com/Yanis0alpha/Modern-Apps-Expressive",
                )
            }
        }
        item(key = "about-license") {
            SettingsTile(
                shape = stackedTileShape(3, AboutSlots),
                modifier = settingsTileSlot(3),
                onClick = { ExternalIntents.openUrl(context, LICENSE_URL) },
            ) {
                SettingsTileText(
                    stringResource(R.string.about_license),
                    stringResource(R.string.about_license_value),
                )
            }
        }
        item(key = "about-footer") {
            Text(
                stringResource(R.string.about_footer),
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.lg,
                    bottom = Spacing.lg,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The first tile: the logo on its own ink, then the name and its line.
 *
 * The mark is drawn at the logo's own proportions - a 108-unit square with 30 of corner - rather
 * than inside one of the expressive shapes, so the in-app tile and the launcher icon are the same
 * picture at two sizes.
 */
@Composable
private fun VeyroTile(shape: Shape, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.veyro_mark),
                contentDescription = null,
                modifier = Modifier
                    .size(MarkSize)
                    .clip(RoundedCornerShape(percent = 28))
                    .background(BrandInk)
                    .padding(Spacing.sm),
            )
            Spacer(Modifier.height(Spacing.md))
            Text("Veyro", style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.about_tagline),
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.xs,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
