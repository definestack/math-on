package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.stats.MatchStats
import com.mathtugofwar.app.stats.OpponentRecord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StatsScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows vs Friends percentages by default, and switches to vs Computer on tap`() {
        val stats = MatchStats(
            vsHuman = OpponentRecord(wins = 3, losses = 1, aborted = 2),
            vsComputer = OpponentRecord(wins = 1, losses = 3, aborted = 0),
        )
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        composeRule.onNodeWithTag("stats-tab-human").assertExists()
        composeRule.onNodeWithTag("stats-tab-computer").assertExists()
        // vsHuman: 6 games total -- 3 wins = 50%, 1 loss = 17%, 2 aborted = 33%.
        composeRule.onNodeWithText("50%").assertExists()
        composeRule.onNodeWithText("17%").assertExists()
        composeRule.onNodeWithText("33%").assertExists()
        composeRule.onNodeWithText("6").assertExists()

        composeRule.onNodeWithTag("stats-tab-computer").performClick()

        // vsComputer: 4 games total -- 1 win = 25%, 3 losses = 75%, 0 aborted = 0%.
        composeRule.onNodeWithText("25%").assertExists()
        composeRule.onNodeWithText("75%").assertExists()
        composeRule.onNodeWithText("0%").assertExists()
        composeRule.onNodeWithText("4").assertExists()
        composeRule.onNodeWithText("50%").assertDoesNotExist()
    }

    @Test
    fun `shows 0 percent for every outcome, and 0 total games, when none have been played`() {
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = {}) }

        // Wins, Losses and Aborted all read 0% with no games played yet.
        composeRule.onAllNodesWithText("0%").assertCountEquals(3)
        composeRule.onNodeWithText("0").assertExists()
    }

    @Test
    fun `tapping the Home button calls onBack`() {
        var backCount = 0
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = { backCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, backCount)
    }
}
