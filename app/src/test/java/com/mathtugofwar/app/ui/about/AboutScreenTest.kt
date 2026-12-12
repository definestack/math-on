package com.mathtugofwar.app.ui.about

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import `in`.definestack.mathon.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AboutScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the app name and real version, with no tagline`() {
        composeRule.setContent { AboutScreen() }

        composeRule.onNodeWithText("Math-On").assertIsDisplayed()
        composeRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeRule.onNodeWithText("Jungle Math Adventure").assertDoesNotExist()
    }

    @Test
    fun `shows the app icon`() {
        composeRule.setContent { AboutScreen() }

        composeRule.onNodeWithTag("app-icon").assertIsDisplayed()
    }

    @Test
    fun `shows the Define Stack credit`() {
        composeRule.setContent { AboutScreen() }

        composeRule.onNodeWithText("Made by").assertIsDisplayed()
        composeRule.onNodeWithText("Define Stack").assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { AboutScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
