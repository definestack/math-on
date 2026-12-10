package com.mathtugofwar.app.ui.waiting

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WaitingForOpponentScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `renders the waiting message`() {
        composeRule.setContent { WaitingForOpponentScreen() }
        composeRule.onNodeWithText("Waiting for opponent…").assertExists()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { WaitingForOpponentScreen(onHome = { homeCount++ }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
