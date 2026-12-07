package com.mathtugofwar.app.ui.roster

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.Animal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RosterPickScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `all seven animals are shown and tapping one selects only that one`() {
        composeRule.setContent { RosterPickScreen(onPicked = {}) }
        Animal.entries.forEach { animal ->
            composeRule.onNodeWithTag("roster-card-$animal").assertExists()
        }
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertIsSelected()
        composeRule.onNodeWithTag("roster-card-${Animal.BUNNY}").assertIsNotSelected()
    }

    @Test
    fun `confirm is disabled until a pick is made, then invokes onPicked with that animal`() {
        var picked: Animal? = null
        composeRule.setContent { RosterPickScreen(onPicked = { picked = it }) }
        composeRule.onNodeWithText("Confirm").assertIsNotEnabled()
        composeRule.onNodeWithTag("roster-card-${Animal.KOALA}").performClick()
        composeRule.onNodeWithText("Confirm").assertIsEnabled().performClick()
        assertEquals(Animal.KOALA, picked)
    }

    @Test
    fun `shows a heading and each animal's species label`() {
        composeRule.setContent { RosterPickScreen(onPicked = {}) }
        composeRule.onNodeWithText("Choose your animal").assertExists()
        Animal.entries.forEach { animal ->
            composeRule.onNodeWithText(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() }).assertExists()
        }
    }

    @Test
    fun `the Home button calls onBack`() {
        var backCalled = false
        composeRule.setContent { RosterPickScreen(onPicked = {}, onBack = { backCalled = true }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertTrue(backCalled)
    }
}
