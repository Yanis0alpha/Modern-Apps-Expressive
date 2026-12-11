package com.vayunmathur.youpipe.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vayunmathur.youpipe.platform.VideoRowState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith

/**
 * The phone feed card: the info panel under the capture, and the two tap targets (the card
 * opens the video, the overflow button opens the channel menu).
 */
@RunWith(AndroidJUnit4::class)
class VideoFeedCardTest {

    @get:Rule
    val rule = createComposeRule()

    private fun row() = VideoRowState(
        videoID = 21,
        title = "Feed Card Title",
        author = "Seeded Chan",
        stats = "3 views",
        reason = "you watch a lot of feeds",
        channelKey = "seeded chan",
    )

    @Test
    fun showsTitleStatsChannelAndReason() {
        rule.setContent { VideoFeedCard(row = row(), openVideo = {}) }
        rule.onNodeWithText("Feed Card Title").assertIsDisplayed()
        rule.onNodeWithText("3 views").assertIsDisplayed()
        rule.onNodeWithText("Seeded Chan").assertIsDisplayed()
        rule.onNodeWithText("Why: you watch a lot of feeds").assertIsDisplayed()
    }

    @Test
    fun clickOpensItsVideo() {
        var opened: Long? = null
        rule.setContent { VideoFeedCard(row = row(), openVideo = { opened = it }) }
        rule.onNodeWithText("Feed Card Title").performClick()
        assertEquals(21L, opened)
    }

    @Test
    fun overflowDispatchesItsActions() {
        val events = mutableListOf<String>()
        rule.setContent {
            VideoFeedCard(
                row = row(),
                openVideo = {},
                overflowActions = listOf("Not interested" to { events += "not" }),
            )
        }
        // The overflow button carries no content description of its own, so find it the way the
        // home screen test does: click the card's clickable nodes until the menu opens.
        val clickableCount = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().size
        var menuOpen = false
        for (i in 0 until clickableCount) {
            rule.onAllNodes(hasClickAction())[i].performClick()
            rule.waitForIdle()
            if (rule.onAllNodes(hasText("Not interested")).fetchSemanticsNodes().isNotEmpty()) {
                menuOpen = true
                break
            }
        }
        assertTrue(menuOpen, "overflow menu never opened among $clickableCount clickable nodes")
        rule.onNodeWithText("Not interested").performClick()
        assertEquals(listOf("not"), events)
    }
}
