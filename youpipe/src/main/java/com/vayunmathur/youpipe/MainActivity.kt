package com.vayunmathur.youpipe

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.vayunmathur.library.ui.LocalRefreshMode
import com.vayunmathur.library.ui.MaActivity
import com.vayunmathur.library.ui.RefreshMode
import com.vayunmathur.library.util.DataStoreUtils
import com.vayunmathur.library.util.OfflineAware
import com.vayunmathur.youpipe.data.SubscriptionRepository
import com.vayunmathur.youpipe.network.parseSharedVideoId
import com.vayunmathur.youpipe.platform.DEFAULT_PAGE_KEY
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.YouPipeViewModelFactory
import com.vayunmathur.youpipe.platform.defaultBackStack
import com.vayunmathur.youpipe.ui.DynamicColorKey
import com.vayunmathur.youpipe.ui.LocalDarkTheme
import com.vayunmathur.youpipe.ui.PaletteKey
import com.vayunmathur.youpipe.ui.RefreshModeKey
import com.vayunmathur.youpipe.ui.ThemeMode
import com.vayunmathur.youpipe.ui.ThemeModeKey
import com.vayunmathur.youpipe.ui.VeyroPalette
import com.vayunmathur.youpipe.ui.VeyroTheme

/** Main Activity: a ma activity implementation for main activity. */
class MainActivity : MaActivity() {
    private val youPipeViewModel: YouPipeViewModel by viewModels {
        YouPipeViewModelFactory(
            application,
            SubscriptionRepository.get(application),
        )
    }
    private lateinit var initialBackStack: List<Route>

    override fun onCreateBeforeContent() {
        // Touch the VM so its init { setupHourlyTask(...) } runs at startup
        // (replaces the previous LaunchedEffect(Unit) in setContent).
        youPipeViewModel
        initialBackStack = resolveInitialBackStack(intent)
    }

    /**
     * Veyro's palette — the hue the appearance page chose, in the brightness it chose — or the
     * wallpaper's colours when the phone has them and the user asked for them.
     *
     * Read here rather than from the view model because the theme wraps everything the activity
     * draws, the first frame included: the store's synchronous read is the initial value, so the
     * app never paints itself in one palette and then swaps to another.
     */
    @Composable
    override fun AppTheme(content: @Composable () -> Unit) {
        val store = remember { DataStoreUtils.getInstance(this) }
        val dynamicColor by store.booleanFlow(DynamicColorKey, true)
            .collectAsState(initial = store.getBoolean(DynamicColorKey, true))
        val paletteID by store.stringFlow(PaletteKey)
            .collectAsState(initial = store.getString(PaletteKey))
        val themeModeID by store.stringFlow(ThemeModeKey)
            .collectAsState(initial = store.getString(ThemeModeKey))
        val refreshModeID by store.stringFlow(RefreshModeKey)
            .collectAsState(initial = store.getString(RefreshModeKey))
        val dark = when (ThemeMode.from(themeModeID)) {
            ThemeMode.Dark -> true
            ThemeMode.Light -> false
            ThemeMode.Auto -> isSystemInDarkTheme()
        }
        // Bar icons are window state, not composition: a light theme on a phone in dark mode would
        // otherwise keep white icons over its paper pages and lose them.
        LaunchedEffect(dark) { applyBarStyle(dark) }

        // The pull's mode lives here rather than in each page: it is how this app answers a
        // finger, and every scaffold in it should answer the same way.
        CompositionLocalProvider(
            LocalDarkTheme provides dark,
            LocalRefreshMode provides RefreshMode.from(refreshModeID),
        ) {
            VeyroTheme(
                dynamicColor = dynamicColor,
                dark = dark,
                palette = VeyroPalette.from(paletteID),
                content = content,
            )
        }
    }

    /** Light icons over a dark app, dark icons over a light one; no scrim either way. */
    private fun applyBarStyle(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    @Composable
    override fun Content() {
        OfflineAware {
            Navigation(initialBackStack, youPipeViewModel)
        }
    }

    /**
     * Decide the initial backstack at launch. A shared YouTube URL (ACTION_SEND) routes to the
     * video, optionally seeding an add-to-Watch-later or add-to-playlist dialog depending on which
     * share target was tapped. Otherwise a `watch` deep-link wins; failing that, fall back to the
     * user's chosen default page (see [DEFAULT_PAGE_KEY]), defaulting to Home. Read synchronously
     * here because this runs in [onCreate] before `setContent`.
     */
    private fun resolveInitialBackStack(intent: Intent): List<Route> {
        if (intent.action == Intent.ACTION_APPLICATION_PREFERENCES) {
            return listOf(Route.Settings)
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val videoID = intent.getStringExtra(Intent.EXTRA_TEXT)?.let { parseSharedVideoId(it) }
            if (videoID != null) {
                // The aliases live in the manifest's package, which is the namespace - not the
                // application id `packageName` reports - so they are matched by suffix.
                val shareTarget = intent.component?.className.orEmpty()
                return when {
                    shareTarget.endsWith(".ShareWatchLater") ->
                        listOf(Route.Home, Route.VideoPage(videoID), Route.AddToWatchLater(videoID))
                    shareTarget.endsWith(".SharePlaylist") ->
                        listOf(
                            Route.Home,
                            Route.VideoPage(videoID),
                            Route.AddToPlaylist(videoID, includeWatchLater = false),
                        )
                    else -> listOf(Route.Home, Route.VideoPage(videoID))
                }
            }
        }
        val uri = intent.data
        // Total parse: watch, youtu.be, /shorts/, /live/ and /embed/ links route to the
        // video; anything without an 11-char id (channel pages, playlists, garbage `v`
        // params that used to crash videoURLtoID in onCreate) falls through to default.
        if (uri != null) {
            parseSharedVideoId(uri.toString())?.let { videoID ->
                return listOf(Route.Home, Route.VideoPage(videoID))
            }
        }
        return defaultBackStack(DataStoreUtils.getInstance(this).getString(DEFAULT_PAGE_KEY))
    }
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        // Previously we stopped PlaybackService when PiP closed (isFinishing). New behavior:
        // Keep audio playing and switch to audio-only when PiP is dismissed. PlaybackService
        // handles the audio-only switch via track selection override; we do NOT stop it here.
    }

    override fun onDestroy() {
        // Only stop service when truly destroying the whole activity, not when entering PiP.
        // When the user swipes away PiP window, system destroys activity with isFinishing=true,
        // but we want to KEEP audio (background playback). So we do NOT stop service here.
        // PlaybackService's own onTaskRemoved will handle final cleanup when notification is
        // dismissed or user explicitly stops.
        super.onDestroy()
    }
}
