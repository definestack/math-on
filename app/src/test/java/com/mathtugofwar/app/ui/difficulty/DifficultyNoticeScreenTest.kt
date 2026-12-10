package com.mathtugofwar.app.ui.difficulty

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.DifficultyTier
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

@RunWith(RobolectricTestRunner::class)
class DifficultyNoticeScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `while the host's tier has not arrived, shows a waiting message and no Continue button`() {
        composeRule.setContent { DifficultyNoticeScreen(tier = null, onContinue = {}) }

        composeRule.onNodeWithText("Waiting for your friend to choose a difficulty…").assertExists()
        composeRule.onNodeWithText("Continue").assertDoesNotExist()
        composeRule.onNodeWithTag("host-tier-choice").assertDoesNotExist()
    }

    @Test
    fun `once the host's tier arrives, shows it and a working Continue button`() {
        var continued = false
        composeRule.setContent {
            DifficultyNoticeScreen(tier = DifficultyTier.TIMBER, onContinue = { continued = true })
        }

        composeRule.onNodeWithTag("host-tier-choice").assertExists()
        composeRule.onNodeWithText("Your friend chose: ${DifficultyTier.TIMBER.displayName}").assertExists()
        composeRule.onNodeWithText("Continue").performClick()
        assertEquals(true, continued)
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent {
            DifficultyNoticeScreen(tier = null, onContinue = {}, onHome = { homeCount++ })
        }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
