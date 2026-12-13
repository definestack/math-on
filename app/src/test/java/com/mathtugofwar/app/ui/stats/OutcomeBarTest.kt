package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mathtugofwar.app.stats.OpponentRecord
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

@RunWith(RobolectricTestRunner::class)
class OutcomeBarTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows a Win Loss Abort legend with percentages for a populated record`() {
        composeRule.setContent {
            OutcomeBar(record = OpponentRecord(wins = 3, losses = 1, aborted = 2))
        }

        // 6 games total: 3 wins = 50%, 1 loss = 17%, 2 aborted = 33%.
        composeRule.onNodeWithText("Win 50%").assertExists()
        composeRule.onNodeWithText("Loss 17%").assertExists()
        composeRule.onNodeWithText("Abort 33%").assertExists()
    }

    @Test
    fun `renders without crashing when one outcome count is zero but the total is not`() {
        composeRule.setContent {
            OutcomeBar(record = OpponentRecord(wins = 1, losses = 3, aborted = 0))
        }

        composeRule.onNodeWithText("Abort 0%").assertExists()
    }

    @Test
    fun `shows a No games yet legend and no percentages when total is zero`() {
        composeRule.setContent { OutcomeBar(record = OpponentRecord()) }

        composeRule.onNodeWithText("No games yet").assertExists()
        composeRule.onNodeWithText("Win 0%").assertDoesNotExist()
    }
}
