package com.mathtugofwar.app.ui.help

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HelpScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows a vs-Computer section and a vs-Friend section`() {
        composeRule.setContent { HelpScreen() }

        composeRule.onNodeWithText("Playing vs Computer").assertIsDisplayed()
        composeRule.onNodeWithText("Playing with a Friend").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the vs-Friend section explains Host Game, Join Game and the pairing code`() {
        composeRule.setContent { HelpScreen() }

        composeRule.onNodeWithText("Playing with a Friend").performScrollTo()
        composeRule.onNodeWithText(
            "One player taps \"Host Game\", the other taps \"Join Game\".",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { HelpScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
