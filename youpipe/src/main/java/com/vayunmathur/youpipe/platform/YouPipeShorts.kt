package com.vayunmathur.youpipe.platform

import androidx.lifecycle.viewModelScope
import com.vayunmathur.library.log.Log
import com.vayunmathur.youpipe.data.RecommendationPreferences
import com.vayunmathur.youpipe.domain.Candidate
import com.vayunmathur.youpipe.domain.ChannelPref
import com.vayunmathur.youpipe.domain.ContentFilters
import com.vayunmathur.youpipe.domain.InterestProfile
import com.vayunmathur.youpipe.domain.RecSource
import com.vayunmathur.youpipe.domain.RecommendationWeights
import com.vayunmathur.youpipe.domain.buildInterestProfile
import com.vayunmathur.youpipe.domain.rankRecommendations
import com.vayunmathur.youpipe.network.searchVideos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val TAG = "YouPipeShorts"

/**
 * What the shorts feed treats as a short, in seconds.
 *
 * The domain keeps its own figure for the feed's "hide shorts" filter, private to the ranking;
 * this is the same one, and the two must agree or the page would hold videos the feed counts as
 * short.
 */
internal const val SHORTS_MAX_SECONDS = 60L

/** The query that finds shorts: on YouTube they carry the tag in their title. */
private const val SHORTS_QUERY = "#shorts"

/** How many queries one load spends at most, so a load is a page or two of results. */
private const val SHORTS_QUESTIONS = 2

/**
 * Builds the shorts feed.
 *
 * It is gathered rather than borrowed. The home feed's recommendations look like the obvious
 * source, and they were the first thing this page used - but they are filtered by the viewer's own
 * content settings, and "hide shorts", a minimum duration and a maximum duration all remove short
 * videos from them on purpose. A page that is only about shorts cannot be fed by a list that may
 * legitimately contain none.
 *
 * So the same candidate sources are gathered - trending, subscriptions, top channels, related,
 * search - with the duration filters lifted, and the pool is then cut to the shorts themselves
 * before ranking: what comes out is the shortest half of everything the app already knows, ordered
 * by the same scoring the feed uses. Blocks and muted keywords still apply; those are about what
 * the viewer never wants to see, not about the shape of the feed.
 *
 * Search is asked too, and asked first, because the sources above are built for a feed of
 * long videos: a page of trending is a page of ten-minute essays, and a shorts page that opens on
 * an empty screen because nothing else was short would be a page that never works for anybody
 * without a watching history.
 */
fun YouPipeViewModel.loadShorts() {
    // One load at a time: the page asks on every visit, and a second ask while the first is still
    // talking to the network would only race it.
    if (shortsLoadingMutable.value) return
    // Raised before the coroutine rather than inside it, so a second ask arriving in the same
    // frame still sees the first one - the flag is what makes the ask idempotent, and a flag set a
    // dispatch later is not.
    shortsLoadingMutable.value = true
    viewModelScope.launch(Dispatchers.IO) {
        try {
            val history = repository.historyStore.getAllHistoryVideos()
            val subs = repository.subscriptionStore.getAllSubscriptions()
            val prefs = repository.recommendationStore.getRecommendationPreferences()
                ?: RecommendationPreferences()
            val now = Clock.System.now()
            val weights = RecommendationWeights.fromPreferences(prefs)
            val profile = buildInterestProfile(history, now, weights)

            // The feed's content filters, minus the ones about length: they exist to keep shorts
            // out of the feed, and this page is the one place that must not obey them.
            val feedPrefs = prefs.copy(
                hideShorts = false,
                minDurationSec = 0,
                maxDurationSec = 0,
            )
            val candidates = coroutineScope {
                val fromSources = async(Dispatchers.IO) {
                    gatherCandidates(profile, feedPrefs, subs, history)
                }
                val fromSearch = async(Dispatchers.IO) { shortsSearches(profile) }
                // The sources are feeds of long videos, so they are held to the length. The
                // search is not: it was asked for shorts, and the extractor commonly reports no
                // duration for them - a number that is missing is not the same as a video that is
                // long, and holding the query to it left this page with the two items that
                // happened to arrive with one.
                fromSources.await().filter { it.video.duration in 1..SHORTS_MAX_SECONDS } +
                    fromSearch.await().filter {
                        it.video.duration <= 0 || it.video.duration in 1..SHORTS_MAX_SECONDS
                    }
            }

            val channelPrefs = repository.recommendationStore.getAllChannelPreferences().associate {
                it.channelKey to ChannelPref(it.multiplier, it.blocked, it.pinned)
            }
            val mutedKeywords = repository.recommendationStore.getAllKeywordPreferences()
                .filter { it.muted }.map { it.keyword }.toSet()

            val ranked = rankRecommendations(
                candidates = candidates,
                history = history,
                subNames = subs.map { it.name.lowercase() }.toSet(),
                now = now,
                weights = weights,
                channelPrefs = channelPrefs,
                mutedKeywords = mutedKeywords,
                contentFilters = ContentFilters(),
                // Nothing is suppressed for having been shown in the feed: a short seen as a row
                // on the home page has not been watched, and hiding it here would leave the page
                // with whatever the feed happened to skip.
                recentlyShown = emptyMap(),
            )
            shortsMutable.value = ranked.map { it.video }.distinctBy { it.videoID }
        } catch (e: java.io.IOException) {
            Log.error(TAG, "Shorts error", e)
        } catch (e: IllegalStateException) {
            Log.error(TAG, "Shorts error", e)
        } catch (e: org.schabi.newpipe.extractor.exceptions.ExtractionException) {
            Log.error(TAG, "Shorts error", e)
        }
        shortsLoadingMutable.value = false
    }
}

/**
 * Shorts found by asking for them: the tagged ones, then the viewer's own subject matter.
 *
 * The second query is what keeps this from being a page of generic clips: "topics I watch" plus
 * the word shorts is the search a person would make themselves, and it finds the short-form of
 * exactly what the rest of the app is about.
 */
private suspend fun YouPipeViewModel.shortsSearches(profile: InterestProfile): List<Candidate> =
    candidatesOrEmpty("Shorts search") {
        val queries = buildList {
            add(SHORTS_QUERY)
            profile.keywordWeights.entries
                .maxByOrNull { it.value }
                ?.key
                ?.let { add("$it shorts") }
        }
        queries.take(SHORTS_QUESTIONS).flatMap { query ->
            searchVideos(query).map { Candidate(it, RecSource.SEARCH) }
        }
    }
