package com.mathtugofwar.app.ui.privacy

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
class PrivacyPolicyScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the summary section`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithText("Your Privacy").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Math-On does not collect, store, transmit, or share any personal data.",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `shows the last-updated date and who develops the App`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithText("Last updated: December 13, 2026", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Define Stack", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the data section explains game stats stay on the device`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-data-card").performScrollTo()
        composeRule.onNodeWithText("What We Collect").assertIsDisplayed()
        composeRule.onNodeWithText(
            "stay only on your own device",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the data section explains the display name is shown only to who you connect with`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-data-card").performScrollTo()
        composeRule.onNodeWithText(
            "shown to the nearby device you choose to play with",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the multiplayer section explains the Nearby Connections permissions`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-multiplayer-card").performScrollTo()
        composeRule.onNodeWithText("Playing with a Friend").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Nearby Connections API",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the children's privacy section is shown`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-children-card").performScrollTo()
        composeRule.onNodeWithText("Children's Privacy").assertIsDisplayed()
    }

    @Test
    fun `the contact section shows the support email`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-contact-card").performScrollTo()
        composeRule.onNodeWithText("anu.viswan@gmail.com", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { PrivacyPolicyScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
