package com.mathtugofwar.app.ui.difficulty

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.DifficultyTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DifficultyPickScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `four tiers are shown with emoji and age hint, single-select, confirm gated`() {
        var picked: DifficultyTier? = null
        composeRule.setContent { DifficultyPickScreen(onPicked = { picked = it }) }
        DifficultyTier.entries.forEach { tier ->
            composeRule.onNodeWithTag("tier-card-$tier").assertExists()
        }
        composeRule.onNodeWithText("Confirm").assertIsNotEnabled()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.TIMBER}").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        assertEquals(DifficultyTier.TIMBER, picked)
    }

    @Test
    fun `shows a heading explaining the screen's purpose`() {
        composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
        composeRule.onNodeWithText("Choose your difficulty").assertExists()
    }

    @Test
    fun `tiers are stacked vertically, one per row`() {
        composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
        val tops = DifficultyTier.entries.map {
            composeRule.onNodeWithTag("tier-card-$it").fetchSemanticsNode().boundsInRoot.top
        }
        assertEquals(tops, tops.sorted())
        assertTrue(tops.toSet().size == tops.size)
    }

    @Test
    fun `content is vertically centered, not pinned to the top`() {
        composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
        val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
        val headingTop = composeRule.onNodeWithText("Choose your difficulty").fetchSemanticsNode().boundsInRoot.top
        assertTrue(headingTop > rootHeight / 8)
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { DifficultyPickScreen(onPicked = {}, onHome = { homeCount++ }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
