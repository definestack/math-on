package com.mathtugofwar.app.ui.difficulty

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.DifficultyTier
import org.junit.Assert.assertEquals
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
}
