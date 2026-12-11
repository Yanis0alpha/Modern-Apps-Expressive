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
 * The phone home grid cell: the title/stats tile, the channel tile and the two tap targets
 * (the card opens the video, the overflow tile opens the channel menu).
 */
@RunWith(AndroidJUnit4::class)
class VideoGridCardTest {

    @get:Rule
    val rule = createComposeRule()

    private fun row() = VideoRowState(
        videoID = 21,
        title = "Grid Card Title",
        author = "Seeded Chan",
        stats = "3 views",
        reason = "you watch a lot of grids",
        channelKey = "seeded chan",
    )

    @Test
    fun showsTitleStatsChannelAndReason() {
        rule.setContent { VideoGridCard(row = row(), openVideo = {}) }
        rule.onNodeWithText("Grid Card Title").assertIsDisplayed()
        rule.onNodeWithText("3 views").assertIsDisplayed()
        rule.onNodeWithText("Seeded Chan").assertIsDisplayed()
        rule.onNodeWithText("Why: you watch a lot of grids").assertIsDisplayed()
    }

    @Test
    fun clickOpensItsVideo() {
        var opened: Long? = null
        rule.setContent { VideoGridCard(row = row(), openVideo = { opened = it }) }
        rule.onNodeWithText("Grid Card Title").performClick()
        assertEquals(21L, opened)
    }

    @Test
    fun overflowDispatchesItsActions() {
        val events = mutableListOf<String>()
        rule.setContent {
            VideoGridCard(
                row = row(),
                openVideo = {},
                overflowActions = listOf("Not interested" to { events += "not" }),
            )
        }
        // The overflow tile carries no content description of its own, so find it the way the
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
