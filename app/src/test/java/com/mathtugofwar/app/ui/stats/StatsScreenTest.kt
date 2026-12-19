package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.stats.MatchOutcome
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
    fun `shows both opponents' scorecards at once, with no tab to tap`() {
        val stats = MatchStats(
            vsHuman = OpponentRecord(wins = 3, losses = 1, aborted = 2),
            vsComputer = OpponentRecord(wins = 1, losses = 3, aborted = 0),
        )
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        composeRule.onNodeWithTag("stats-card-human").assertExists()
        composeRule.onNodeWithTag("stats-card-computer").assertExists()
        // vsHuman: 6 games -- 3 wins = 50%, 1 loss = 17%, 2 aborted = 33%.
        composeRule.onNodeWithText("Win 50%").assertExists()
        composeRule.onNodeWithText("Loss 17%").assertExists()
        composeRule.onNodeWithText("Abort 33%").assertExists()
        composeRule.onNodeWithText("6 games").assertExists()
        // vsComputer: 4 games -- 1 win = 25%, 3 losses = 75%, 0 aborted = 0%.
        composeRule.onNodeWithText("Win 25%").assertExists()
        composeRule.onNodeWithText("Loss 75%").assertExists()
        composeRule.onNodeWithText("Abort 0%").assertExists()
        composeRule.onNodeWithText("4 games").assertExists()
    }

    @Test
    fun `shows the empty state for both cards when nothing has been played`() {
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = {}) }

        composeRule.onAllNodesWithText("No games yet").assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(10)
    }

    @Test
    fun `tapping the Home button calls onBack`() {
        var backCount = 0
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = { backCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, backCount)
    }

    @Test
    fun `each card's pip row shows that opponent's own recent outcomes, not the other's`() {
        val stats = MatchStats(
            vsHuman = OpponentRecord(wins = 1, recentOutcomes = listOf(MatchOutcome.WIN, MatchOutcome.LOSS)),
            vsComputer = OpponentRecord(wins = 1, recentOutcomes = listOf(MatchOutcome.ABORTED)),
        )
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        val humanPips = composeRule
            .onNode(hasTestTag("streak-pip-row") and hasAnyAncestor(hasTestTag("stats-card-human")))
            .onChildren()
        humanPips[0].assertContentDescriptionEquals("Empty")
        humanPips[1].assertContentDescriptionEquals("Empty")
        humanPips[2].assertContentDescriptionEquals("Empty")
        humanPips[3].assertContentDescriptionEquals("Win")
        humanPips[4].assertContentDescriptionEquals("Loss")

        val computerPips = composeRule
            .onNode(hasTestTag("streak-pip-row") and hasAnyAncestor(hasTestTag("stats-card-computer")))
            .onChildren()
        computerPips[0].assertContentDescriptionEquals("Empty")
        computerPips[1].assertContentDescriptionEquals("Empty")
        computerPips[2].assertContentDescriptionEquals("Empty")
        computerPips[3].assertContentDescriptionEquals("Empty")
        computerPips[4].assertContentDescriptionEquals("Aborted")
    }

    @Test
    fun `a record with wins but no recorded history yet shows all 5 pips as Empty`() {
        val stats = MatchStats(vsHuman = OpponentRecord(wins = 5))
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        val humanPips = composeRule
            .onNode(hasTestTag("streak-pip-row") and hasAnyAncestor(hasTestTag("stats-card-human")))
            .onChildren()
        repeat(5) { index -> humanPips[index].assertContentDescriptionEquals("Empty") }
    }
}
