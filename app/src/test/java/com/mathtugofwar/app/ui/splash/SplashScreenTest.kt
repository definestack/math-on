package com.mathtugofwar.app.ui.splash

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SplashScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the Math-On banner and all seven critters`() {
        composeRule.setContent { SplashScreen() }
        composeRule.onNodeWithTag("splash-screen").assertExists()
        composeRule.onNodeWithText("Math-On").assertExists()
        com.mathtugofwar.app.domain.Animal.entries.forEach {
            composeRule.onNodeWithTag("splash-critter-$it").assertExists()
        }
    }

    // Regression for a review finding: the banner used PlankPanel, which always fills its max
    // width, so the plank tag spanned the whole screen and hid the rope and poles it was meant to
    // hang between. The banner must stay narrower than the screen.
    @Test
    fun `the banner is a narrow plank, not a full-width bar hiding the rope and poles`() {
        composeRule.setContent { SplashScreen() }
        val rootWidth = composeRule.onRoot().fetchSemanticsNode().size.width
        val bannerWidth = composeRule.onNodeWithTag("splash-banner").fetchSemanticsNode().size.width
        assertTrue(bannerWidth < rootWidth * 0.8f)
    }
}
