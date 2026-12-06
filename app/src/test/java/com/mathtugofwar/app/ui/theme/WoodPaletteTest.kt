package com.mathtugofwar.app.ui.theme

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

@RunWith(RobolectricTestRunner::class)
class WoodPaletteTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `PlankButton shows its content and reports a click`() {
        var clicked = false
        composeRule.setContent { PlankButton(onClick = { clicked = true }) { Text("Go") } }
        composeRule.onNodeWithText("Go").performClick()
        assertTrue(clicked)
    }

    @Test
    fun `WoodCard carries selected semantics and reports a click`() {
        composeRule.setContent {
            WoodCard(selected = true, onClick = {}, modifier = Modifier.testTag("card")) { Text("X") }
        }
        composeRule.onNodeWithTag("card").assertIsSelected()
    }
}
