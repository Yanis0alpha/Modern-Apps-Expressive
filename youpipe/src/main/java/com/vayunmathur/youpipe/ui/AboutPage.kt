package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.AppScaffold
import com.vayunmathur.library.ui.ExperimentalMaterial3Api
import com.vayunmathur.library.ui.ExternalIntents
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

/** The size of the mark, and how many entries stand under it. */
private val MarkSize = 112.dp
private const val AboutSlots = 3

/**
 * Who this build is.
 *
 * A fork needs a face of its own or it is just the app it forked with a different name in the
 * launcher, so the page opens on Veyro's mark: a V holding a play triangle - the two things the
 * app is, one word and one control, drawn by hand rather than cropped from an icon set.
 *
 * Under it, the three facts a fork owes its users: which build this is, where the source lives,
 * and what it is licensed under. The footer says whose fork it is.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPage(backStack: NavBackStack<Route>) {
    val context = LocalContext.current

    AppScaffold(
        title = stringResource(R.string.about_title),
        backStack = backStack,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg, bottom = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(MarkSize),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    VeyroMark(
                        Modifier
                            .fillMaxSize()
                            .padding(Spacing.md),
                    )
                }
                Spacer(Modifier.height(Spacing.lg))
                Text("Veyro", style = MaterialTheme.typography.headlineMedium)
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

            SettingsTile(
                shape = stackedTileShape(0, AboutSlots),
                modifier = settingsTileSlot(0),
            ) {
                SettingsTileText(
                    stringResource(R.string.about_version),
                    BuildConfig.VERSION_NAME,
                )
            }
            SettingsTile(
                shape = stackedTileShape(1, AboutSlots),
                modifier = settingsTileSlot(1),
                onClick = { ExternalIntents.openUrl(context, SOURCE_URL) },
            ) {
                SettingsTileText(
                    stringResource(R.string.about_source),
                    "github.com/Yanis0alpha/Modern-Apps-Expressive",
                )
            }
            SettingsTile(
                shape = stackedTileShape(2, AboutSlots),
                modifier = settingsTileSlot(2),
                onClick = { ExternalIntents.openUrl(context, LICENSE_URL) },
            ) {
                SettingsTileText(
                    stringResource(R.string.about_license),
                    stringResource(R.string.about_license_value),
                )
            }

            Text(
                stringResource(R.string.about_footer),
                modifier = Modifier.padding(
                    start = Spacing.lg,
                    end = Spacing.lg,
                    top = Spacing.lg,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.lg))
        }
    }
}

/**
 * The mark: a V, and a play triangle cradled in its mouth.
 *
 * Drawn in one colour and two strokes, so it reads at 20 dp in a launcher and at 112 dp here, and
 * so the fork's identity is code rather than an asset someone has to keep exporting.
 */
@Composable
private fun VeyroMark(modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.12f
        val leftShoulder = Offset(w * 0.17f, h * 0.22f)
        val rightShoulder = Offset(w * 0.83f, h * 0.22f)
        val apex = Offset(w * 0.5f, h * 0.82f)
        drawLine(ink, leftShoulder, apex, strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(ink, rightShoulder, apex, strokeWidth = stroke, cap = StrokeCap.Round)
        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.3f)
            lineTo(w * 0.42f, h * 0.56f)
            lineTo(w * 0.63f, h * 0.43f)
            close()
        }
        drawPath(play, ink)
    }
}
