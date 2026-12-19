package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onChildren
import com.mathtugofwar.app.stats.MatchOutcome
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StreakPipRowTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `always renders exactly 5 pips, regardless of history length`() {
        composeRule.setContent { StreakPipRow(recentOutcomes = emptyList()) }
        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(5)
    }

    @Test
    fun `fills missing history with placeholders on the left, real outcomes on the right`() {
        composeRule.setContent {
            StreakPipRow(recentOutcomes = listOf(MatchOutcome.WIN, MatchOutcome.LOSS))
        }

        val pips = composeRule.onNode(hasTestTag("streak-pip-row")).onChildren()
        pips[0].assertContentDescriptionEquals("Empty")
        pips[1].assertContentDescriptionEquals("Empty")
        pips[2].assertContentDescriptionEquals("Empty")
        pips[3].assertContentDescriptionEquals("Win")
        pips[4].assertContentDescriptionEquals("Loss")
    }

    @Test
    fun `a full 5-entry history fills every pip with no placeholders`() {
        composeRule.setContent {
            StreakPipRow(
                recentOutcomes = listOf(
                    MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.LOSS, MatchOutcome.ABORTED, MatchOutcome.WIN,
                ),
            )
        }

        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(0)
        val pips = composeRule.onNode(hasTestTag("streak-pip-row")).onChildren()
        pips[4].assertContentDescriptionEquals("Win")
    }
}
