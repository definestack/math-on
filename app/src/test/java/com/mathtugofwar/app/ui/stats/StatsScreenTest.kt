package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun `shows Win Loss Aborted counts for both opponent kinds`() {
        val stats = MatchStats(
            vsHuman = OpponentRecord(wins = 3, losses = 1, aborted = 2),
            vsComputer = OpponentRecord(wins = 5, losses = 0, aborted = 1),
        )
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        composeRule.onNodeWithTag("stats-vs-human").assertExists()
        composeRule.onNodeWithTag("stats-vs-computer").assertExists()
        composeRule.onNodeWithText("Wins: 3").assertExists()
        composeRule.onNodeWithText("Losses: 1").assertExists()
        composeRule.onNodeWithText("Aborted: 2").assertExists()
        composeRule.onNodeWithText("Wins: 5").assertExists()
        composeRule.onNodeWithText("Aborted: 1").assertExists()
    }

    @Test
    fun `tapping Back calls onBack`() {
        var backCount = 0
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = { backCount++ }) }

        // The button sits below the fold in the test window's small default size, so it needs an
        // explicit scroll into view before performClick() can dispatch a hit at its real bounds.
        composeRule.onNodeWithText("Back").performScrollTo().performClick()

        assertEquals(1, backCount)
    }
}
