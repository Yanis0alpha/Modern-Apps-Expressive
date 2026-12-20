package com.vayunmathur.youpipe

import com.vayunmathur.library.util.NavKey
import kotlinx.serialization.Serializable

/** Contract for route. */
@Serializable
sealed interface Route : NavKey {
    /** Home tab (search / recommendations feed). */
    @Serializable
    data object Home : Route

    /** Subscriptions tab. */
    @Serializable
    data object Subscriptions : Route

    /** Watch history page, reached from the Profile tab. */
    @Serializable
    data object History : Route

    /** Saved (playlists / downloads hub) page, reached from the Profile tab. */
    @Serializable
    data object Saved : Route

    /** Settings tab. */
    @Serializable
    data object Settings : Route

    /**
     * The vertical feed of short videos.
     *
     * A tab of its own, next to Home. It began as a route pushed over the feed, on the argument
     * that it was another way of seeing the same recommendations - but a bar without it is a bar
     * that hides the smaller half of what the app has to watch, and swiping a feed is not a detour
     * from the app's content, it is most of it.
     */
    @Serializable
    data object Shorts : Route

    /**
     * The Profile tab: one door for everything that belongs to the viewer.
     *
     * History and Saved used to have a place each in the bar, which spent two of its five on lists
     * that are read far less often than the feeds are. They live here now - Downloads with them -
     * so Shorts can take a place without the bar growing a sixth item or losing one of the tabs
     * that opens a feed.
     */
    @Serializable
    data object Profile : Route

    /** Immutable value describing video page; carries videoID. */
    @Serializable
    data class VideoPage(val videoID: Long) : Route

    /** Immutable value describing channel page; carries channelID. */
    @Serializable
    data class ChannelPage(val channelID: String): Route

    /** Immutable value describing subscription videos page; carries category. */
    @Serializable
    data class SubscriptionVideosPage(val category: String?): Route

    /** Immutable value describing create subscription category; carries id. */
    @Serializable
    data class CreateSubscriptionCategory(val id: String?): Route

    /** Singleton holding downloads state and operations. */
    @Serializable
    data object Downloads: Route

    /** Immutable value describing playlist detail; carries playlistId. */
    @Serializable
    data class PlaylistDetail(val playlistId: Long): Route

    /** Singleton holding create playlist state and operations. */
    @Serializable
    data object CreatePlaylist: Route

    /** Immutable value describing add to playlist; carries videoID, includeWatchLater. */
    @Serializable
    data class AddToPlaylist(val videoID: Long, val includeWatchLater: Boolean = true): Route

    /** Immutable value describing add to watch later; carries videoID. */
    @Serializable
    data class AddToWatchLater(val videoID: Long): Route

    /** Singleton holding settings general state and operations. */
    @Serializable
    data object SettingsGeneral: Route

    /** The appearance page: Veyro's palette and the wallpaper-colour switch. */
    @Serializable
    data object SettingsAppearance: Route

    /** Singleton holding settings sponsor block state and operations. */
    @Serializable
    data object SettingsSponsorBlock: Route

    /** Singleton holding settings recommendations state and operations. */
    @Serializable
    data object SettingsRecommendations: Route

    /** Singleton holding settings data state and operations. */
    @Serializable
    data object SettingsData: Route

    /** Singleton holding manage interests state and operations. */
    @Serializable
    data object ManageInterests: Route

    /** Singleton holding the about page: the fork's own identity. */
    @Serializable
    data object About: Route

    /**
     * Clear-watch-history confirmation dialog (`DialogPage()`). The action
     * needs no arguments: the host clears the whole history and pops.
     */
    @Serializable
    data object ClearHistoryDialog : Route

    /**
     * Download-options dialog for one video (`DialogPage()`). Only the video
     * identity travels in the route; the offered streams are read from the
     * loaded video state by the host, and the chosen stream URLs return
     * through the result registry (`RESULT_DOWNLOAD_OPTIONS`).
     */
    @Serializable
    data class DownloadOptionsDialog(val videoID: Long) : Route
}
