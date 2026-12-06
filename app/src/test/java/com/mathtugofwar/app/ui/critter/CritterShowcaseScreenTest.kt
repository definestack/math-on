package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.mathtugofwar.app.domain.Animal
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CritterShowcaseScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows all seven critters with their species name`() {
        composeRule.setContent { CritterShowcaseScreen() }
        Animal.entries.forEach { animal ->
            composeRule.onNodeWithTag("showcase-$animal").assertExists()
            composeRule.onNodeWithText(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() }).assertExists()
        }
    }
}
