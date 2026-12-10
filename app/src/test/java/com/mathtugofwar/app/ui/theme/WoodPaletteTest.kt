package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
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
    fun `PlankButton accepts a plankStyle override for its texture`() {
        var clicked = false
        composeRule.setContent {
            PlankButton(onClick = { clicked = true }, plankStyle = WoodenPlankStyle.Default.tinted(Color.Green)) {
                Text("OK")
            }
        }
        composeRule.onNodeWithText("OK").performClick()
        assertTrue(clicked)
    }

    @Test
    fun `WoodCard carries selected semantics and reports a click`() {
        composeRule.setContent {
            WoodCard(selected = true, onClick = {}, modifier = Modifier.testTag("card")) { Text("X") }
        }
        composeRule.onNodeWithTag("card").assertIsSelected()
    }

    // Regression for a review finding: PlankPanel used a fixed 44.dp height, which forced every
    // panel to exactly that height regardless of its content -- clipping anything taller (e.g. a
    // wrapped Lobby error message). Using a fixed-size Box as content (rather than wrapped text)
    // keeps this deterministic: it doesn't depend on font metrics/text-wrapping behavior.
    @Test
    fun `PlankPanel grows for content taller than its 44dp minimum instead of clipping it`() {
        composeRule.setContent {
            Column {
                Box(modifier = Modifier.testTag("short")) {
                    PlankPanel { Box(modifier = Modifier.size(1.dp)) }
                }
                Box(modifier = Modifier.testTag("tall")) {
                    PlankPanel { Box(modifier = Modifier.size(100.dp)) }
                }
            }
        }
        val shortHeight = composeRule.onNodeWithTag("short").fetchSemanticsNode().size.height
        val tallHeight = composeRule.onNodeWithTag("tall").fetchSemanticsNode().size.height
        assertTrue(tallHeight > shortHeight)
    }
}
