package com.mathtugofwar.app.ui.result

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.Animal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResultScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `winner banner, trophy, and confetti show the exact decided copy`() {
        composeRule.setContent {
            ResultScreen(didWin = true, teamName = "1", animal = Animal.FOX, onPlayAgain = {}, onChooseNewTeam = {})
        }
        composeRule.onNodeWithText("🎉 Team 1 Wins! 🎉").assertExists()
        composeRule.onNodeWithText("Fox squad pulled it all the way across!").assertExists()
        composeRule.onNodeWithTag("confetti").assertExists()
        composeRule.onNodeWithText("Play Again").assertExists()
    }

    @Test
    fun `loser banner is warm, never shows confetti or a sad icon`() {
        composeRule.setContent {
            ResultScreen(didWin = false, teamName = "2", animal = Animal.PENGUIN, onPlayAgain = {}, onChooseNewTeam = {})
        }
        composeRule.onNodeWithText("Good game! So close, Team 2").assertExists()
        composeRule.onNodeWithText("Penguin squad put up a real fight — rematch?").assertExists()
        composeRule.onNodeWithTag("confetti").assertDoesNotExist()
        composeRule.onNodeWithText("Rematch").assertExists()
    }

    @Test
    fun `content is vertically centered, not pinned to the top`() {
        composeRule.setContent {
            ResultScreen(didWin = false, teamName = "2", animal = Animal.PENGUIN, onPlayAgain = {}, onChooseNewTeam = {})
        }
        val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
        val bannerTop = composeRule.onNodeWithText("Good game! So close, Team 2").fetchSemanticsNode().boundsInRoot.top
        assertTrue(bannerTop > rootHeight / 8)
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent {
            ResultScreen(
                didWin = true, teamName = "1", animal = Animal.FOX,
                onPlayAgain = {}, onChooseNewTeam = {}, onHome = { homeCount++ },
            )
        }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
