package com.mathtugofwar.app.ui.strength

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.ComputerStrength
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComputerStrengthPickScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `three strengths are shown, and tapping one picks it immediately`() {
        var picked: ComputerStrength? = null
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = { picked = it }) }
        ComputerStrength.entries.forEach { strength ->
            composeRule.onNodeWithTag("strength-card-$strength").assertExists()
        }
        composeRule.onNodeWithText("Confirm").assertDoesNotExist()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.INTERMEDIATE}").performClick()
        assertEquals(ComputerStrength.INTERMEDIATE, picked)
    }

    @Test
    fun `shows a heading distinct from the math-level screen's`() {
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = {}) }
        composeRule.onNodeWithText("Choose the computer's strength").assertExists()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = {}, onHome = { homeCount++ }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
