package com.mathtugofwar.app.ui.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `the username field is pre-filled with the current username`() {
        composeRule.setContent { SettingsScreen(currentUsername = "Fox 42", onSave = {}) }
        composeRule.onNodeWithTag("username-input").assertTextContains("Fox 42")
    }

    @Test
    fun `Save is disabled for a blank name, then calls onSave with the trimmed text`() {
        var saved: String? = null
        composeRule.setContent { SettingsScreen(currentUsername = "Fox 42", onSave = { saved = it }) }

        composeRule.onNodeWithTag("username-input").performTextReplacement("   ")
        composeRule.onNodeWithText("Save").assertIsNotEnabled()

        composeRule.onNodeWithTag("username-input").performTextReplacement("  Captain Fox  ")
        composeRule.onNodeWithText("Save").assertIsEnabled().performClick()

        assertEquals("Captain Fox", saved)
    }

    @Test
    fun `the How to Play button calls onHelp`() {
        var helpCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onHelp = { helpCount++ })
        }
        composeRule.onNodeWithText("How to Play").performClick()
        assertEquals(1, helpCount)
    }

    @Test
    fun `the About button calls onAbout`() {
        var aboutCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onAbout = { aboutCount++ })
        }
        composeRule.onNodeWithText("About").performClick()
        assertEquals(1, aboutCount)
    }

    @Test
    fun `the Privacy Policy button calls onPrivacyPolicy`() {
        var privacyPolicyCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onPrivacyPolicy = { privacyPolicyCount++ })
        }
        composeRule.onNodeWithText("Privacy Policy").performClick()
        assertEquals(1, privacyPolicyCount)
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onHome = { homeCount++ })
        }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
