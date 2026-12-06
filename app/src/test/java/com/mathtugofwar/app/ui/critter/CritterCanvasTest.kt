package com.mathtugofwar.app.ui.critter

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.critterShapeFor
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CritterCanvasTest {

    @get:Rule val composeRule = createComposeRule()

    // NOTE: ComposeContentTestRule.setContent may only be called once per test (it throws
    // "Cannot call setContent twice per test!" otherwise), so unlike the brief's literal
    // per-animal setContent-in-a-loop sketch, all animals are composed in one setContent call
    // here. The assertion and per-animal Critter(...) call are otherwise unchanged.
    @Test
    fun `critter renders without throwing for every animal`() {
        composeRule.setContent {
            Column {
                Animal.entries.forEach { animal ->
                    Critter(shape = critterShapeFor(animal, teamColor = Color.Red))
                }
            }
        }
        composeRule.onRoot().assertExists()
    }
}
