package com.vayunmathur.youpipe.ui

import com.vayunmathur.library.ui.IconHome
import com.vayunmathur.library.ui.IconPerson
import com.vayunmathur.library.ui.IconPlay
import com.vayunmathur.library.ui.IconSettings
import com.vayunmathur.library.ui.IconSubscriptions
import com.vayunmathur.library.ui.RouteTab
import com.vayunmathur.library.util.DialogPage
import com.vayunmathur.library.util.EntryProviderScope
import com.vayunmathur.library.util.MorphPage
import com.vayunmathur.library.util.NavBackStack
import com.vayunmathur.library.util.SiblingPage
import com.vayunmathur.youpipe.Route
import com.vayunmathur.youpipe.platform.YouPipeViewModel
import com.vayunmathur.youpipe.ui.dialogs.AddToPlaylist
import com.vayunmathur.youpipe.ui.dialogs.AddToWatchLater
import com.vayunmathur.youpipe.ui.dialogs.ClearHistoryDialog
import com.vayunmathur.youpipe.ui.dialogs.CreatePlaylist
import com.vayunmathur.youpipe.ui.dialogs.CreateSubscriptionCategory
import com.vayunmathur.youpipe.ui.dialogs.DownloadOptionsDialog

/**
 * The bar: the three feeds, the viewer's own things behind one door, and the app's settings.
 *
 * Five, which is what the floating pill has room for. History and Saved were two of those five
 * until Shorts asked for a place; together they became Profile, so the bar still says five and
 * gains the feed that needed it.
 */
internal fun navigationTabs(): List<RouteTab<Route>> = listOf(
    RouteTab(Route.Home, "Home", { IconHome() }),
    RouteTab(Route.Shorts, "Shorts", { IconPlay() }),
    RouteTab(Route.Subscriptions, "Subscriptions", { IconSubscriptions() }),
    RouteTab(Route.Profile, "Profile", { IconPerson() }),
    RouteTab(Route.Settings, "Settings", { IconSettings() }),
)

internal fun EntryProviderScope<Route>.siblingEntries(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    entry<Route.Home>(metadata = SiblingPage()) { SearchPage(backStack, ypvm) }
    entry<Route.Shorts>(metadata = SiblingPage()) { ShortsPage(backStack, ypvm) }
    entry<Route.Subscriptions>(metadata = SiblingPage()) { SubscriptionsPage(backStack, ypvm) }
    entry<Route.Profile>(metadata = SiblingPage()) { ProfilePage(backStack, ypvm) }
    // Not tabs any more: these are descended into from the Profile hub, so they arrive with the
    // hierarchical slide and leave the hub underneath them for Back.
    entry<Route.History> { HistoryPage(backStack, ypvm) }
    entry<Route.Saved> { SavedPage(backStack, ypvm) }
    entry<Route.Settings>(metadata = SiblingPage()) { SettingsPage(backStack, ypvm) }
}

internal fun EntryProviderScope<Route>.detailEntries(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    // Morph, not Fullscreen: the feed row's title travels into the title under the player, and
    // a morph only works against a crossfade - the immersive scale would move the target while
    // the title is still on its way to it.
    entry<Route.VideoPage>(metadata = MorphPage()) {
        VideoPage(backStack, ypvm, it.videoID)
    }
    // Morph: a subscription row carries its avatar and name up into the header here. The other
    // ways in - a search result, a video's author line - are unkeyed and simply crossfade.
    entry<Route.ChannelPage>(metadata = MorphPage()) {
        ChannelPage(backStack, ypvm, it.channelID)
    }
    entry<Route.SubscriptionVideosPage> {
        SubscriptionVideosPage(backStack, ypvm, it.category)
    }
    entry<Route.CreateSubscriptionCategory>(metadata = DialogPage()) {
        CreateSubscriptionCategory(backStack, ypvm, it.id)
    }
    entry<Route.Downloads> {
        DownloadedVideosPage(backStack, ypvm)
    }
    entry<Route.PlaylistDetail>(metadata = MorphPage()) {
        PlaylistDetailPage(backStack, ypvm, it.playlistId)
    }
    entry<Route.CreatePlaylist>(metadata = DialogPage()) {
        CreatePlaylist(backStack, ypvm)
    }
    entry<Route.AddToPlaylist>(metadata = DialogPage()) {
        AddToPlaylist(backStack, ypvm, it.videoID, it.includeWatchLater)
    }
    entry<Route.AddToWatchLater>(metadata = DialogPage()) {
        AddToWatchLater(backStack, ypvm, it.videoID)
    }
}

internal fun EntryProviderScope<Route>.dialogEntries(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    entry<Route.ClearHistoryDialog>(metadata = DialogPage()) {
        ClearHistoryDialog(backStack, ypvm)
    }
    entry<Route.DownloadOptionsDialog>(metadata = DialogPage()) {
        DownloadOptionsDialog(backStack, ypvm, it.videoID)
    }
}

internal fun EntryProviderScope<Route>.settingsEntries(
    backStack: NavBackStack<Route>,
    ypvm: YouPipeViewModel,
) {
    entry<Route.SettingsGeneral> {
        GeneralSettingsPage(backStack, ypvm)
    }
    entry<Route.SettingsSponsorBlock> {
        SponsorBlockSettingsPage(backStack, ypvm)
    }
    entry<Route.SettingsRecommendations> {
        RecommendationsSettingsPage(backStack, ypvm)
    }
    entry<Route.SettingsAppearance> {
        AppearancePage(backStack, ypvm)
    }
    entry<Route.SettingsData> {
        DataSettingsPage(backStack, ypvm)
    }
    entry<Route.ManageInterests> {
        ManageInterestsPage(backStack, ypvm)
    }
    entry<Route.About> {
        AboutPage(backStack)
    }
}
