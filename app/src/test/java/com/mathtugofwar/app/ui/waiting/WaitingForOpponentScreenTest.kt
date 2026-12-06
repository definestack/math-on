package com.mathtugofwar.app.ui.waiting

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
}
