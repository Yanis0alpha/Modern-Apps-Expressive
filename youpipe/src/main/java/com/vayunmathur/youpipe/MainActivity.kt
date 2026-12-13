package com.vayunmathur.youpipe

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.vayunmathur.library.ui.MaActivity
import com.vayunmathur.library.util.DataStoreUtils
import com.vayunmathur.library.util.OfflineAware
import com.vayunmathur.youpipe.data.SubscriptionRepository
import com.vayunmathur.youpipe.network.parseSharedVideoId
import com.vayunmathur.youpipe.platform.DEFAULT_PAGE_KEY
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.platform.YouPipeViewModelFactory
import com.vayunmathur.youpipe.platform.defaultBackStack
import com.vayunmathur.youpipe.ui.DynamicColorKey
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
     * Veyro's palette, or wallpaper colours when the phone has them and the user asked for them:
     * see [VeyroTheme] and the appearance page's switch. Read here rather than from the view
     * model because the theme wraps everything the activity draws, the first frame included.
     */
    @Composable
    override fun AppTheme(content: @Composable () -> Unit) {
        val store = remember { DataStoreUtils.getInstance(this) }
        val dynamicColor by store.booleanFlow(DynamicColorKey, true)
            .collectAsState(initial = store.getBoolean(DynamicColorKey, true))
        VeyroTheme(dynamicColor = dynamicColor, content = content)
    }

    /**
     * The pre-Android-12 palette is dark whatever the system is set to, so those devices get
     * dark scrims and light bar icons: otherwise the bars follow the *system's* light mode and
     * come out white over a black app.
     */
    override fun applyEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            enableEdgeToEdge()
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            )
        }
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
