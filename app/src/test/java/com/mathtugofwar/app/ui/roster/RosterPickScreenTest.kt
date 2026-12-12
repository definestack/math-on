package com.mathtugofwar.app.ui.roster

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.Animal
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Must match the private `GRID_COLUMNS` in [RosterPickScreen]. */
private const val GRID_COLUMNS = 4

@RunWith(RobolectricTestRunner::class)
class RosterPickScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `all animals are shown and tapping one selects only that one`() {
        composeRule.setContent { RosterPickScreen(onPicked = {}) }
        Animal.entries.forEach { animal ->
            composeRule.onNodeWithTag("roster-card-$animal").assertExists()
        }
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertIsSelected()
        composeRule.onNodeWithTag("roster-card-${Animal.BUNNY}").assertIsNotSelected()
    }

    @Test
    fun `tapping a card invokes onPicked with that animal immediately, with no separate Confirm step`() {
        var picked: Animal? = null
        composeRule.setContent { RosterPickScreen(onPicked = { picked = it }) }
        composeRule.onNodeWithText("Confirm").assertDoesNotExist()
        composeRule.onNodeWithTag("roster-card-${Animal.KOALA}").performClick()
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
    fun `the last row of animal cards is centered, not left-packed, when it's not a full row`() {
        composeRule.setContent { RosterPickScreen(onPicked = {}) }
        val lastRow = Animal.entries.chunked(GRID_COLUMNS).last()
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().size.width
        val firstCardLeft = composeRule.onNodeWithTag("roster-card-${lastRow.first()}").fetchSemanticsNode().boundsInRoot.left
        val lastCardRight = composeRule.onNodeWithTag("roster-card-${lastRow.last()}").fetchSemanticsNode().boundsInRoot.right
        val lastRowCenter = (firstCardLeft + lastCardRight) / 2f
        assertTrue(
            "last row center ($lastRowCenter) should be near the screen center (${rootWidth / 2f})",
            abs(lastRowCenter - rootWidth / 2f) < 10f,
        )
    }

    @Test
    fun `the Home button calls onBack`() {
        var backCalled = false
        composeRule.setContent { RosterPickScreen(onPicked = {}, onBack = { backCalled = true }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertTrue(backCalled)
    }
}
